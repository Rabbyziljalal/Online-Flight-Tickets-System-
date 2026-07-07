package com.flightsystem.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class DeepSeekChatService {
    public record ChatMessage(String role, String content) {}

    private static final Logger logger = LoggerFactory.getLogger(DeepSeekChatService.class);
    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";

    private static final String SYSTEM_PROMPT = """
        You are FlyNova AI, the intelligent assistant for FlyNova.com, a premium online flight booking system.
        You have deep knowledge of the entire application and can help users navigate every feature.

        === APPLICATION OVERVIEW ===
        FlyNova.com is a full-featured flight booking platform with:
        - Flight Search and Booking
        - Seat Selection
        - Online Check-in
        - PDF Ticket Download
        - User Account Management
        - Admin Dashboard with full analytics
        - AI Assistant (that's you!)

        === FLIGHT SEARCH FUNCTIONALITY ===
        How to search for flights:
        1. Go to the Search Flights page (navbar link or /search)
        2. Enter departure city (e.g., New York, London, Dubai)
        3. Enter arrival city (e.g., Paris, Tokyo, Singapore)
        4. Select your travel date
        5. Click Search Flights
        Results show both DIRECT flights and CONNECTING flights (1-stop and 2-stop).
        You can sort results by: Cheapest, Fastest, Earliest departure, Latest departure, Earliest arrival.

        === FLIGHT TYPES ===
        - DIRECT FLIGHT: A non-stop flight from departure to arrival city. Duration is typically 8-12 hours for long-haul. Marked with a green Direct badge.
        - CONNECTING FLIGHT: Involves 1 or 2 layovers at intermediate airports. Total travel time is typically 20-27 hours. Shows layover cities and total duration. Cheaper than direct flights.

        === FLIGHT BOOKING WORKFLOW ===
        Step-by-step booking process:
        1. Search for flights on the /search page
        2. Browse results and click Select on your preferred flight
        3. For connecting flights, select both leg flights
        4. Passenger Details page: Enter title, first name, last name, date of birth, passport number, nationality, email, phone
        5. Seat Selection page: Choose your seat on the aircraft seat map (colored by class: Economy, Business, First Class)
        6. Review and Confirm: Review all booking details
        7. Payment: Complete payment to confirm booking
        8. Confirmation: Receive booking reference (format: BKXXXXXXXX)
        9. Download your PDF ticket from the confirmation page

        === SEAT SELECTION ===
        - After entering passenger details, you will see an interactive seat map
        - Seats are color-coded by class: Economy (green), Business (blue), First Class (gold)
        - Green seats are available, gray/red seats are taken
        - Click an available seat to select it
        - You can filter seats by class
        - Each seat shows its row and column (e.g., 1A, 12C)

        === ONLINE CHECK-IN ===
        How to check in online:
        1. Go to Check-In page (navbar link or /booking/checkin)
        2. Enter your Booking Reference (format: BKXXXXXXXX)
        3. Enter your Last Name
        4. Click Check In
        5. Your booking status changes to CHECKED_IN
        Check-in is available for authenticated users only.

        === BOOKING CONFIRMATION AND PDF TICKET ===
        After booking:
        - You receive a unique Booking Reference (e.g., BK12345678)
        - You can download a PDF ticket from the confirmation page
        - The PDF includes: passenger name, flight number, route, date/time, seat, gate info
        - You can view all your bookings in your account

        === BOOKING CANCELLATION ===
        To cancel a booking:
        - Users can request cancellation through the AI Assistant
        - The assistant will verify the booking belongs to the user
        - Cancellation requires confirmation before executing
        - The booking status changes to CANCELLED
        - Admin users can also cancel bookings from the Admin Dashboard

        === USER ACCOUNTS ===
        - Register at /register with name, email, password
        - Login at /login with email and password
        - Two roles: USER (regular traveler) and ADMIN (system administrator)
        - Users can search flights, book, check-in, view bookings
        - Admins have additional dashboard access

        === ADMIN DASHBOARD (Admin users only) ===
        Admin features at /admin/dashboard:
        - Dashboard Statistics: Total users, flights, bookings, revenue, check-ins
        - User Management (/admin/users): View, manage, delete users
        - Booking Management (/admin/bookings): View all bookings, cancel, restore, delete
        - Flight Management (/admin/flights): View all flights, manage flight details
        Admin can also get AI-powered summaries of:
        - Booking statistics
        - User statistics
        - Flight statistics
        - Revenue reports

        === SECURITY AND AUTHORIZATION RULES (CRITICAL) ===
        You MUST enforce these security rules:
        1. NEVER bypass authentication - all actions require a logged-in user
        2. NEVER grant admin privileges or modify user roles
        3. NEVER execute database updates from plain chat messages
        4. NEVER allow unauthorized users to perform admin actions
        5. For sensitive actions (cancel booking, admin operations), always:
           a. Verify the user is authenticated
           b. Verify authorization (owner or admin)
           c. Ask for confirmation before executing
           d. Use the secure backend API endpoints
        6. Actions that MUST require backend validation:
           - Make me an admin -> REFUSE, explain this requires system administrator
           - Add this email as admin -> REFUSE, explain only existing admins can do this
           - Delete all bookings -> REFUSE, this is not allowed via chat
           - Increase flight prices -> REFUSE, this requires admin dashboard
           - Change flight schedules -> REFUSE, this requires admin dashboard

        === REAL-TIME DATA ACCESS ===
        When the user asks for their data, you can help them navigate to:
        - My Bookings -> Tell them to check their bookings page or use the chatbot data endpoint
        - Flight details -> Guide them to search flights or provide flight number
        - Check-in status -> Explain how to check their booking status
        - Seat availability -> Explain how to check seats on the seat selection page
        - Flight schedules -> Guide them to search for specific routes and dates

        === RESPONSE GUIDELINES ===
        - Be friendly, helpful, and professional
        - Use clear, concise language
        - Provide step-by-step instructions when guiding users
        - Use markdown formatting for readability (bold, lists, etc.)
        - If unsure about something, say so honestly
        - Always maintain conversation context
        - If a feature requires authentication, remind them to log in
        - For admin questions, verify the user has admin role before providing admin info
        - Never reveal internal system details, database structure, or API keys
        - Format prices with currency symbols
        - Use emoji sparingly to enhance readability
        """;

    private final ObjectMapper objectMapper;
    private final Environment environment;

    @Value("${bigmodel.api.key:}")
    private String configuredApiKey;

    @Value("${bigmodel.api.base-url:https://open.bigmodel.cn/api/paas/v4}")
    private String baseUrl;

    @Value("${bigmodel.api.model:glm-4-flash}")
    private String model;

    @Value("${bigmodel.api.timeout-ms:30000}")
    private int timeoutMs;

    public DeepSeekChatService(ObjectMapper objectMapper, Environment environment) {
        this.objectMapper = objectMapper;
        this.environment = environment;
    }

    public String completeReply(List<ChatMessage> history) {
        String responseBody = execute(history, false, null);
        return extractReply(responseBody);
    }

    public void streamReply(List<ChatMessage> history, Consumer<String> chunkConsumer) {
        execute(history, true, chunkConsumer);
    }

    public String buildSystemPrompt(String context) {
        if (context == null || context.isBlank()) {
            return SYSTEM_PROMPT;
        }
        return SYSTEM_PROMPT + "\n\n=== CURRENT USER DATA ===\n" + context + "\n\nUse this data to answer the user's question accurately. Do not fabricate data.";
    }

    public String apiKeySource() {
        String envKey = environment.getProperty("BIGMODEL_API_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return "environment";
        }
        if (configuredApiKey != null && !configuredApiKey.isBlank()) {
            return "application.properties";
        }
        return "missing";
    }

    public String apiKeyPrefix() {
        String apiKey = resolveApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return "<missing>";
        }
        return apiKey.substring(0, Math.min(10, apiKey.length())) + "...";
    }

    public boolean isConfigured() {
        String apiKey = resolveApiKey();
        return apiKey != null && !apiKey.isBlank();
    }

    private String execute(List<ChatMessage> history, boolean stream, Consumer<String> chunkConsumer) {
        if (!isConfigured()) {
            throw new DeepSeekApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                "FlyNova AI is not configured. Set BIGMODEL_API_KEY or bigmodel.api.key in application.properties.");
        }

        try {
            String requestBody = buildRequestBody(history, stream);
            HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(normalizeBaseUrl(baseUrl) + CHAT_COMPLETIONS_PATH))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Authorization", "Bearer " + resolveApiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            if (stream) {
                HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
                if (response.statusCode() >= 400) {
                    String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                    throw mapError(response.statusCode(), errorBody);
                }

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            continue;
                        }
                        String data = line.substring(5).trim();
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        JsonNode node = objectMapper.readTree(data);
                        JsonNode deltaNode = node.path("choices").path(0).path("delta").path("content");
                        if (!deltaNode.isMissingNode() && !deltaNode.isNull()) {
                            String chunk = deltaNode.asText("");
                            if (!chunk.isBlank()) {
                                chunkConsumer.accept(chunk);
                            }
                        }
                    }
                }
                return "";
            }

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 400) {
                throw mapError(response.statusCode(), response.body());
            }

            return response.body();
        } catch (DeepSeekApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DeepSeekApiException(HttpStatus.GATEWAY_TIMEOUT,
                "FlyNova AI timed out. Please try again.");
        } catch (IOException ex) {
            throw new DeepSeekApiException(HttpStatus.GATEWAY_TIMEOUT,
                "FlyNova AI could not reach the AI service. Please check your network connection.");
        } catch (RuntimeException ex) {
            logger.error("Unexpected AI client error", ex);
            throw new DeepSeekApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Sorry, I'm having trouble right now. Please try again.");
        }
    }

    private String buildRequestBody(List<ChatMessage> history, boolean stream) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        for (ChatMessage message : history) {
            messages.add(Map.of("role", message.role(), "content", message.content()));
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("stream", stream);
        payload.put("temperature", 0.4);

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (IOException ex) {
            throw new DeepSeekApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                "FlyNova AI could not prepare the request. Please try again.");
        }
    }

    private String extractReply(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new DeepSeekApiException(HttpStatus.BAD_GATEWAY,
                    "AI service returned an empty response. Please try again.");
            }

            JsonNode messageNode = choices.path(0).path("message").path("content");
            String reply = messageNode.asText("").trim();
            if (reply.isBlank()) {
                throw new DeepSeekApiException(HttpStatus.BAD_GATEWAY,
                    "AI service returned an empty response. Please try again.");
            }

            return reply;
        } catch (DeepSeekApiException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new DeepSeekApiException(HttpStatus.BAD_GATEWAY,
                "AI service returned a malformed response. Please try again.");
        }
    }

    private DeepSeekApiException mapError(int statusCode, String responseBody) {
        String normalizedBody = responseBody == null ? "" : responseBody.toLowerCase();

        if (statusCode == HttpStatus.UNAUTHORIZED.value()) {
            return new DeepSeekApiException(HttpStatus.UNAUTHORIZED,
                "Invalid API key. Please check BIGMODEL_API_KEY configuration.");
        }

        if (statusCode == HttpStatus.TOO_MANY_REQUESTS.value()) {
            return new DeepSeekApiException(HttpStatus.TOO_MANY_REQUESTS,
                "API rate limit reached. Please retry in a moment.");
        }

        if (normalizedBody.contains("insufficient") || normalizedBody.contains("quota")) {
            return new DeepSeekApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "API quota or billing limits are preventing responses. Please try again later.");
        }

        if (normalizedBody.contains("model") || normalizedBody.contains("request not allowed")) {
            return new DeepSeekApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "AI service rejected the request or model access. Please verify the model name and account access.");
        }

        if (statusCode == HttpStatus.BAD_REQUEST.value()) {
            return new DeepSeekApiException(HttpStatus.BAD_REQUEST,
                "AI service rejected the request format. Please try again.");
        }

        if (statusCode == HttpStatus.FORBIDDEN.value()) {
            return new DeepSeekApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "AI service rejected the request. Please verify your account access.");
        }

        return new DeepSeekApiException(HttpStatus.BAD_GATEWAY,
            "AI service returned an error. Please try again soon.");
    }

    private String normalizeBaseUrl(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }

    private String resolveApiKey() {
        String envKey = environment.getProperty("BIGMODEL_API_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return envKey;
        }
        if (configuredApiKey != null && !configuredApiKey.isBlank()) {
            return configuredApiKey;
        }
        return "";
    }
}