package com.flightsystem.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flightsystem.dto.live.AviationFlightCardDto;
import com.flightsystem.dto.live.AviationFlightCardDto.FlightLegDto;
import com.flightsystem.dto.live.AviationSearchResponse;
import com.flightsystem.model.Airport;
import com.flightsystem.repository.AirportRepository;

@Service
public class AviationStackFlightService {
    private static final Logger logger = LoggerFactory.getLogger(AviationStackFlightService.class);

    private final AirportRepository airportRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final String baseUrl;
    private final long cacheTtlMs;
    private final ApiKeyResolution apiKeyResolution;
    private final Map<String, CachedSearch> cache = new ConcurrentHashMap<>();

    public AviationStackFlightService(
        AirportRepository airportRepository,
        ObjectMapper objectMapper,
        Environment environment,
        @Value("${aviationstack.api.key:}") String apiKey,
        @Value("${aviationstack.api.base-url:http://api.aviationstack.com/v1}") String baseUrl,
        @Value("${aviationstack.api.cache-ttl-ms:600000}") long cacheTtlMs
    ) {
        this.airportRepository = airportRepository;
        this.objectMapper = objectMapper;
        this.environment = environment;
        this.baseUrl = baseUrl;
        this.cacheTtlMs = cacheTtlMs;

        this.apiKeyResolution = resolveApiKey();
        if (!StringUtils.hasText(this.apiKeyResolution.key())) {
            throw new IllegalStateException("AviationStack configuration error: no API key was found in system env AVIATIONSTACK_API_KEY, application properties aviationstack.api.key, or imported config files.");
        }

        logger.info("[AviationStack] API key source: {}", this.apiKeyResolution.source());
        logger.info("[AviationStack] API key found: true");
        logger.info("[AviationStack] API key length: {}", this.apiKeyResolution.key().length());
        logger.info("[AviationStack] Loaded AviationStack API key: {}", maskApiKey(this.apiKeyResolution.key()));
        logAviationStackKeySources();
        logger.info("[AviationStack] Request base URL: {}", this.baseUrl);
        logger.info("[AviationStack] Cache TTL (ms): {}", this.cacheTtlMs);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10000);
        requestFactory.setReadTimeout(15000);
        this.restTemplate = new RestTemplate(requestFactory);
    }

    public AviationSearchResponse searchFlights(
        String departureCity,
        String arrivalCity,
        String departureAirportCode,
        String arrivalAirportCode,
        LocalDate departureDate,
        int passengers,
        String cabinClass,
        String sort
    ) {
        ApiKeyResolution resolvedKey = resolveApiKey();
        if (!StringUtils.hasText(resolvedKey.key())) {
            throw new IllegalStateException("AviationStack configuration error: no API key was found at request time.");
        }

        String departureIata = resolveIata(departureAirportCode, departureCity);
        String arrivalIata = resolveIata(arrivalAirportCode, arrivalCity);
        String normalizedCabin = StringUtils.hasText(cabinClass) ? cabinClass.trim() : "Economy";
        int normalizedPassengers = Math.max(1, passengers);
        String cacheKey = String.join("|",
            safe(departureIata),
            safe(arrivalIata),
            departureDate == null ? "" : departureDate.toString(),
            String.valueOf(normalizedPassengers),
            normalizedCabin.toLowerCase(Locale.ROOT)
        );

        CachedSearch cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            logger.info("[AviationStack] Cache hit for {} -> {} on {}", departureIata, arrivalIata, departureDate);
            return new AviationSearchResponse(sortFlights(copyFlights(cached.flights()), sort), cached.source(), cached.fallbackUsed(), cached.message());
        }

        FetchResult fetchResult = fetchFlights(resolvedKey.key(), departureIata, arrivalIata, departureDate, normalizedPassengers, normalizedCabin, resolvedKey.source());
        if (!fetchResult.flights().isEmpty()) {
            cache.put(cacheKey, new CachedSearch(fetchResult.flights(), System.currentTimeMillis() + cacheTtlMs, "aviationstack", false, "Live AviationStack results"));
            return new AviationSearchResponse(sortFlights(copyFlights(fetchResult.flights()), sort), "aviationstack", false, "Live AviationStack results");
        }

        String fallbackReason = StringUtils.hasText(fetchResult.fallbackReason())
            ? fetchResult.fallbackReason()
            : "AviationStack returned no flights for the selected route and date";
        logger.warn("[AviationStack] Fallback triggered reason: {}", fallbackReason);

        List<AviationFlightCardDto> fallbackFlights = mockFlights(departureIata, arrivalIata, departureDate, normalizedPassengers, normalizedCabin);
        cache.put(cacheKey, new CachedSearch(fallbackFlights, System.currentTimeMillis() + cacheTtlMs, "mock", true, fallbackReason));
        return new AviationSearchResponse(sortFlights(copyFlights(fallbackFlights), sort), "mock", true, fallbackReason);
    }

    private FetchResult fetchFlights(
        String resolvedApiKey,
        String departureIata,
        String arrivalIata,
        LocalDate departureDate,
        int passengers,
        String cabinClass,
        String apiKeySource
    ) {
        if (!StringUtils.hasText(resolvedApiKey) || !StringUtils.hasText(departureIata) || !StringUtils.hasText(arrivalIata) || departureDate == null) {
            String reason = "Missing API key or flight query params";
            logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
            return new FetchResult(List.of(), reason);
        }

        URI uri = UriComponentsBuilder.fromHttpUrl(baseUrl)
            .path("/flights")
            .queryParam("access_key", resolvedApiKey)
            .queryParam("dep_iata", departureIata)
            .queryParam("arr_iata", arrivalIata)
            .queryParam("flight_date", departureDate)
            .queryParam("limit", 100)
            .build(true)
            .toUri();

        logger.info("[AviationStack] Request URL: {}", maskRequestUri(uri, resolvedApiKey));
        logger.info("[AviationStack] Request key source: {}", apiKeySource);
        logger.info("[AviationStack] access_key present in request: {}", uri.toString().contains("access_key="));

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.ACCEPT, "application/json");
            ResponseEntity<String> response = restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            logger.info("[AviationStack] Response Status: {}", response.getStatusCode().value());

            String body = response.getBody();
            if (body == null || body.isBlank()) {
                String reason = "AviationStack returned an empty response body";
                logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
                return new FetchResult(List.of(), reason);
            }

            JsonNode root = objectMapper.readTree(body);
            if (root.hasNonNull("error")) {
                JsonNode error = root.path("error");
                String code = error.path("code").asText("unknown_error");
                String message = error.path("message").asText("Unknown AviationStack error");
                String reason = "AviationStack error code " + code + ": " + message;
                logger.warn("[AviationStack] API error body: {}", body);
                logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
                return new FetchResult(List.of(), reason);
            }

            JsonNode data = root.path("data");
            if (!data.isArray() || data.isEmpty()) {
                String reason = "AviationStack returned 0 flights for " + departureIata + " -> " + arrivalIata;
                logger.info("[AviationStack] Response body: {}", body);
                logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
                return new FetchResult(List.of(), reason);
            }

            List<AviationFlightCardDto> cards = new ArrayList<>();
            for (JsonNode flight : data) {
                cards.add(mapFlight(flight, passengers, cabinClass));
            }

            int returnedCount = cards.size();
            int totalCount = root.path("pagination").path("total").asInt(returnedCount);
            logger.info("[AviationStack] Flights Returned: {} (reported total: {})", returnedCount, totalCount);

            return new FetchResult(cards, null);
        } catch (HttpStatusCodeException ex) {
            HttpStatusCode statusCode = ex.getStatusCode();
            String responseBody = ex.getResponseBodyAsString();
            String reason = describeHttpFailure(statusCode.value(), responseBody);
            logger.warn("[AviationStack] Response Status: {}", statusCode.value());
            logger.warn("[AviationStack] Response Body: {}", responseBody);
            logger.warn("[AviationStack] Endpoint restriction reason: {}", reason);
            logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
            return new FetchResult(List.of(), reason);
        } catch (RuntimeException | java.io.IOException ex) {
            String reason = "Unexpected live search failure: " + ex.getMessage();
            logger.warn("[AviationStack] Response Status: unavailable");
            logger.warn("[AviationStack] Response Body: unavailable");
            logger.warn("[AviationStack] Fallback triggered reason: {}", reason);
            return new FetchResult(List.of(), reason);
        }
    }

    private AviationFlightCardDto mapFlight(JsonNode flight, int passengers, String cabinClass) {
        String airlineName = flight.path("airline").path("name").asText("Unknown airline");
        String airlineCode = flight.path("airline").path("iata").asText("");
        String flightNumber = flight.path("flight").path("iata").asText(flight.path("flight").path("number").asText(""));
        String departureTime = flight.path("departure").path("scheduled").asText("");
        String arrivalTime = flight.path("arrival").path("scheduled").asText("");
        String departureAirport = flight.path("departure").path("airport").asText("Departure Airport");
        String arrivalAirport = flight.path("arrival").path("airport").asText("Arrival Airport");
        String departureIata = flight.path("departure").path("iata").asText("--");
        String arrivalIata = flight.path("arrival").path("iata").asText("--");
        String departureTerminal = flight.path("departure").path("terminal").asText("");
        String arrivalTerminal = flight.path("arrival").path("terminal").asText("");
        String status = flight.path("flight_status").asText("scheduled");

        int durationMinutes = calculateDurationMinutes(departureTime, arrivalTime);
        String durationLabel = durationMinutes > 0 ? formatDuration(durationMinutes) : "N/A";
        BigDecimal price = estimatePrice(durationMinutes, airlineName, cabinClass);
        BigDecimal total = price.multiply(BigDecimal.valueOf(Math.max(1, passengers)));

        return new AviationFlightCardDto(
            airlineName,
            airlineLogo(airlineCode, airlineName),
            flightNumber,
            new FlightLegDto(departureAirport, departureIata, departureTime, departureTerminal),
            new FlightLegDto(arrivalAirport, arrivalIata, arrivalTime, arrivalTerminal),
            status,
            durationLabel,
            durationMinutes,
            cabinClass,
            price,
            money(price),
            total,
            money(total),
            flight.path("aircraft").path("iata").asText("A320"),
            "Non-stop",
            "Select Flight",
            "btn btn-sky-navy live-select-btn",
            null,
            null,
            null,
            null
        );
    }

    private List<AviationFlightCardDto> mockFlights(String departureIata, String arrivalIata, LocalDate departureDate, int passengers, String cabinClass) {
        String dep = StringUtils.hasText(departureIata) ? departureIata : "DEP";
        String arr = StringUtils.hasText(arrivalIata) ? arrivalIata : "ARR";
        LocalDateTime base = departureDate == null ? LocalDate.now().atTime(10, 0) : departureDate.atTime(10, 0);
        Random rnd = new Random();

        List<AviationFlightCardDto> flights = new ArrayList<>();

        // Direct flight mocks: durations between 8h and 12h (480-720 min)
        String[][] directAirlines = {
            {"Emirates", "EK", "EK-202", "Airbus A380"},
            {"Qatar Airways", "QR", "QR-512", "Boeing 777"},
            {"Turkish Airlines", "TK", "TK-789", "Boeing 787"},
            {"Singapore Airlines", "SQ", "SQ-306", "Airbus A350"},
            {"Japan Airlines", "JL", "JL-811", "Boeing 787"},
        };
        int[] directPrices = {785, 710, 690, 730, 745};
        int[] directOffsets = {0, 4, 8, 12, 16};
        for (int i = 0; i < directAirlines.length; i++) {
            int durMins = rnd.nextInt(241) + 480; // 480-720 min (8h-12h)
            int h = durMins / 60;
            int m = durMins % 60;
            String durLabel = h + "h " + (m < 10 ? "0" + m : m) + "m";
            LocalDateTime depTime = base.plusHours(directOffsets[i]);
            LocalDateTime arrTime = depTime.plusMinutes(durMins);
            BigDecimal price = new BigDecimal(directPrices[i]);
            BigDecimal total = price.multiply(BigDecimal.valueOf(passengers));
            flights.add(new AviationFlightCardDto(
                directAirlines[i][0],
                "https://pics.avs.io/40/40/" + directAirlines[i][1] + ".png",
                directAirlines[i][2],
                new FlightLegDto(resolveAirportName(dep), dep, depTime.toString(), String.valueOf(i + 1)),
                new FlightLegDto(resolveAirportName(arr), arr, arrTime.toString(), String.valueOf(i + 2)),
                "scheduled",
                durLabel,
                durMins,
                cabinClass,
                price,
                money(price),
                total,
                money(total),
                directAirlines[i][3],
                "Non-stop",
                "Select Flight",
                "btn btn-sky-navy live-select-btn",
                null,
                null,
                null,
                null
            ));
        }

        // Connecting flight mocks: total duration 20h-27h (1200-1620 min)
        String[][] connAirlines = {
            {"Lufthansa", "LH", "LH-410 / LH-511", "Airbus A330 / Boeing 777"},
            {"Etihad Airways", "EY", "EY-228 / EY-335", "Boeing 787 / Airbus A350"},
            {"British Airways", "BA", "BA-117 / BA-204", "Airbus A380 / Boeing 777"},
        };
        int[] connPrices = {650, 680, 670};
        String[] transitAirports = {"DOH", "DXB", "IST"};
        String[] transitNames = {"Hamad International Airport", "Dubai International Airport", "Istanbul Airport"};
        for (int i = 0; i < connAirlines.length; i++) {
            int firstLeg = rnd.nextInt(121) + 300;   // 5h-7h (300-420 min)
            int layover = rnd.nextInt(361) + 480;    // 8h-14h (480-840 min)
            int secondLeg = rnd.nextInt(121) + 300;  // 5h-7h (300-420 min)
            int totalMins = firstLeg + layover + secondLeg;
            // Ensure total is within 20h-27h; if not, adjust layover
            if (totalMins < 1200) {
                layover += (1200 - totalMins);
                totalMins = 1200;
            } else if (totalMins > 1620) {
                layover -= (totalMins - 1620);
                totalMins = 1620;
            }
            int h = totalMins / 60;
            int m = totalMins % 60;
            String durLabel = h + "h " + (m < 10 ? "0" + m : m) + "m";
            LocalDateTime firstDep = base.plusHours(i * 6 + 2);
            LocalDateTime firstArr = firstDep.plusMinutes(firstLeg);
            LocalDateTime secondDep = firstArr.plusMinutes(layover);
            LocalDateTime secondArr = secondDep.plusMinutes(secondLeg);
            BigDecimal price = new BigDecimal(connPrices[i]);
            BigDecimal total = price.multiply(BigDecimal.valueOf(passengers));
            flights.add(new AviationFlightCardDto(
                connAirlines[i][0],
                "https://pics.avs.io/40/40/" + connAirlines[i][1] + ".png",
                connAirlines[i][2],
                new FlightLegDto(resolveAirportName(dep), dep, firstDep.toString(), "1"),
                new FlightLegDto(resolveAirportName(arr), arr, secondArr.toString(), "2"),
                "scheduled",
                durLabel,
                totalMins,
                cabinClass,
                price,
                money(price),
                total,
                money(total),
                connAirlines[i][3],
                "1 Stop",
                "Select Flight",
                "btn btn-sky-navy live-select-btn",
                null,
                null,
                null,
                null
            ));
        }

        return flights;
    }

    private List<AviationFlightCardDto> sortFlights(List<AviationFlightCardDto> flights, String sort) {
        Comparator<AviationFlightCardDto> comparator = Comparator.comparing(AviationFlightCardDto::price);
        if ("fastest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparingInt(AviationFlightCardDto::durationMinutes);
        } else if ("best_value".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(AviationFlightCardDto::totalPrice)
                .thenComparing(AviationFlightCardDto::durationMinutes);
        } else if ("cheapest".equalsIgnoreCase(sort) || !StringUtils.hasText(sort)) {
            comparator = Comparator.comparing(AviationFlightCardDto::price);
        }

        return flights.stream().sorted(comparator).toList();
    }

    private List<AviationFlightCardDto> copyFlights(List<AviationFlightCardDto> flights) {
        return new ArrayList<>(flights);
    }

    private int calculateDurationMinutes(String departureTime, String arrivalTime) {
        try {
            if (!StringUtils.hasText(departureTime) || !StringUtils.hasText(arrivalTime)) {
                return 0;
            }
            OffsetDateTime dep = OffsetDateTime.parse(departureTime);
            OffsetDateTime arr = OffsetDateTime.parse(arrivalTime);
            return (int) Duration.between(dep, arr).toMinutes();
        } catch (Exception ex) {
            return 0;
        }
    }

    private BigDecimal estimatePrice(int durationMinutes, String airlineName, String cabinClass) {
        BigDecimal base = BigDecimal.valueOf(Math.max(120, durationMinutes / 2.0 + 120));
        BigDecimal cabinMultiplier = switch ((cabinClass == null ? "economy" : cabinClass).toLowerCase(Locale.ROOT)) {
            case "premium economy" -> BigDecimal.valueOf(1.3);
            case "business" -> BigDecimal.valueOf(2.1);
            case "first" -> BigDecimal.valueOf(3.0);
            default -> BigDecimal.ONE;
        };
        BigDecimal airlineMultiplier = BigDecimal.valueOf(airlineName == null ? 1.0 : 1.0 + (Math.abs(airlineName.hashCode()) % 18) / 100.0);
        return base.multiply(cabinMultiplier).multiply(airlineMultiplier).setScale(2, RoundingMode.HALF_UP);
    }

    private String airlineLogo(String airlineCode, String airlineName) {
        if (StringUtils.hasText(airlineCode)) {
            return "https://pics.avs.io/40/40/" + airlineCode.toUpperCase(Locale.ROOT) + ".png";
        }
        String cleaned = airlineName == null ? "FL" : airlineName.replaceAll("[^A-Za-z]", "");
        if (cleaned.isBlank()) {
            cleaned = "FL";
        }
        return "https://dummyimage.com/40x40/1a2a5e/ffffff.png&text=" + cleaned.substring(0, Math.min(2, cleaned.length())).toUpperCase(Locale.ROOT);
    }

    private String money(BigDecimal value) {
        return String.format("$%,.2f", value);
    }

    private String formatDuration(int minutes) {
        int hours = minutes / 60;
        int mins = minutes % 60;
        return hours + "h " + mins + "m";
    }

    private String resolveIata(String preferredCode, String term) {
        if (StringUtils.hasText(preferredCode)) {
            return preferredCode.trim().toUpperCase(Locale.ROOT);
        }

        if (!StringUtils.hasText(term)) {
            return "";
        }

        String value = term.trim();
        if (value.length() == 3 && airportRepository.findByCode(value.toUpperCase(Locale.ROOT)).isPresent()) {
            return value.toUpperCase(Locale.ROOT);
        }

        List<Airport> airports = airportRepository
            .findTop15ByCityIgnoreCaseContainingOrNameIgnoreCaseContainingOrCodeIgnoreCaseContainingOrCountryIgnoreCaseContainingOrderByCityAscCodeAsc(value, value, value, value);

        return airports.isEmpty() ? value.substring(0, Math.min(3, value.length())).toUpperCase(Locale.ROOT) : airports.get(0).getCode();
    }

    private String resolveAirportName(String iata) {
        return airportRepository.findByCode(iata)
            .map(Airport::getName)
            .orElse(iata + " International Airport");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String describeHttpFailure(int statusCode, String responseBody) {
        String trimmedBody = responseBody == null ? "" : responseBody.trim();
        String code = extractJsonText(trimmedBody, "code");
        String message = extractJsonText(trimmedBody, "message");

        if (statusCode == 401) {
            return "401 Unauthorized while calling AviationStack" + appendErrorDetails(code, message);
        }
        if (statusCode == 403) {
            return "403 Forbidden while calling AviationStack" + appendErrorDetails(code, message);
        }
        if (statusCode == 429) {
            return "429 Rate limit exceeded while calling AviationStack" + appendErrorDetails(code, message);
        }

        return statusCode + " response from AviationStack" + appendErrorDetails(code, message);
    }

    private String appendErrorDetails(String code, String message) {
        if (!StringUtils.hasText(code) && !StringUtils.hasText(message)) {
            return "";
        }

        StringBuilder builder = new StringBuilder(": ");
        if (StringUtils.hasText(code)) {
            builder.append(code);
        }
        if (StringUtils.hasText(message)) {
            if (StringUtils.hasText(code)) {
                builder.append(" - ");
            }
            builder.append(message);
        }
        return builder.toString();
    }

    private String extractJsonText(String body, String field) {
        if (!StringUtils.hasText(body) || !body.contains("\"" + field + "\"")) {
            return "";
        }

        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode node = root.path("error").path(field);
            return node.isMissingNode() || node.isNull() ? "" : node.asText("");
        } catch (Exception ex) {
            return "";
        }
    }

    private String maskRequestUri(URI uri, String apiKeyValue) {
        if (uri == null) {
            return "";
        }

        String request = uri.toString();
        if (StringUtils.hasText(apiKeyValue)) {
            return request.replace(apiKeyValue, maskApiKey(apiKeyValue));
        }
        return request;
    }

    private String maskApiKey(String value) {
        if (!StringUtils.hasText(value)) {
            return "[missing]";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 8) {
            return trimmed;
        }
        return trimmed.substring(0, 4) + "********" + trimmed.substring(trimmed.length() - 4);
    }

    private ApiKeyResolution resolveApiKey() {
        String systemEnvKey = System.getenv("AVIATIONSTACK_API_KEY");
        if (StringUtils.hasText(systemEnvKey)) {
            return new ApiKeyResolution(systemEnvKey.trim(), "system-env:AVIATIONSTACK_API_KEY");
        }

        String propertyKey = environment.getProperty("aviationstack.api.key");
        if (StringUtils.hasText(propertyKey)) {
            return new ApiKeyResolution(propertyKey.trim(), "spring-property:aviationstack.api.key");
        }

        String envFallback = environment.getProperty("AVIATIONSTACK_API_KEY");
        if (StringUtils.hasText(envFallback)) {
            return new ApiKeyResolution(envFallback.trim(), "spring-property:AVIATIONSTACK_API_KEY");
        }

        return new ApiKeyResolution("", "missing");
    }

    private void logAviationStackKeySources() {
        logger.info("[AviationStack] System.getenv AVIATIONSTACK_API_KEY present: {}", StringUtils.hasText(System.getenv("AVIATIONSTACK_API_KEY")));
        logger.info("[AviationStack] Environment aviationstack.api.key present: {}", StringUtils.hasText(environment.getProperty("aviationstack.api.key")));
        logger.info("[AviationStack] Environment AVIATIONSTACK_API_KEY present: {}", StringUtils.hasText(environment.getProperty("AVIATIONSTACK_API_KEY")));

        if (environment instanceof ConfigurableEnvironment configurableEnvironment) {
            for (PropertySource<?> propertySource : configurableEnvironment.getPropertySources()) {
                if (propertySource instanceof EnumerablePropertySource<?> enumerablePropertySource) {
                    boolean hasLower = enumerablePropertySource.containsProperty("aviationstack.api.key");
                    boolean hasUpper = enumerablePropertySource.containsProperty("AVIATIONSTACK_API_KEY");
                    if (hasLower || hasUpper) {
                        Object lowerValue = hasLower ? enumerablePropertySource.getProperty("aviationstack.api.key") : null;
                        Object upperValue = hasUpper ? enumerablePropertySource.getProperty("AVIATIONSTACK_API_KEY") : null;
                        logger.info("[AviationStack] Property source '{}' supplies aviationstack.api.key: {}", propertySource.getName(), maskForLog(lowerValue));
                        logger.info("[AviationStack] Property source '{}' supplies AVIATIONSTACK_API_KEY: {}", propertySource.getName(), maskForLog(upperValue));
                    }
                }
            }
        }
    }

    private String maskForLog(Object value) {
        if (value == null) {
            return "[missing]";
        }
        String text = String.valueOf(value).trim();
        if (text.isBlank()) {
            return "[empty]";
        }
        if (text.length() <= 8) {
            return text;
        }
        return text.substring(0, 4) + "********" + text.substring(text.length() - 4);
    }

    private record CachedSearch(List<AviationFlightCardDto> flights, long expiresAt, String source, boolean fallbackUsed, String message) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private record ApiKeyResolution(String key, String source) {}

    private record FetchResult(List<AviationFlightCardDto> flights, String fallbackReason) {}
}
