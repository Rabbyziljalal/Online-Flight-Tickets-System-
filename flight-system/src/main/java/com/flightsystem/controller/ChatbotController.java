package com.flightsystem.controller;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flightsystem.model.Booking;
import com.flightsystem.model.BookingFlight;
import com.flightsystem.model.Flight;
import com.flightsystem.model.SeatReservation;
import com.flightsystem.model.User;
import com.flightsystem.repository.BookingRepository;
import com.flightsystem.repository.FlightRepository;
import com.flightsystem.repository.UserRepository;
import com.flightsystem.service.AdminService;
import com.flightsystem.service.DeepSeekApiException;
import com.flightsystem.service.DeepSeekChatService;
import com.flightsystem.service.DeepSeekChatService.ChatMessage;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class ChatbotController {
    private static final Logger logger = LoggerFactory.getLogger(ChatbotController.class);
    private static final String SESSION_HISTORY_KEY = "CHAT_HISTORY";
    private static final int MAX_HISTORY_MESSAGES = 20;
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DeepSeekChatService deepSeekChatService;
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final UserRepository userRepository;
    private final AdminService adminService;

    public ChatbotController(
            DeepSeekChatService deepSeekChatService,
            BookingRepository bookingRepository,
            FlightRepository flightRepository,
            UserRepository userRepository,
            AdminService adminService) {
        this.deepSeekChatService = deepSeekChatService;
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
        this.userRepository = userRepository;
        this.adminService = adminService;
    }

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> request, HttpSession session) {
        String userMessage = request.get("message");
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("reply", "Please enter a message so I can help."));
        }

        // If AI service is not configured, return fallback message
        if (!deepSeekChatService.isConfigured()) {
            String fallbackReply = getFallbackReply(userMessage.trim());
            return ResponseEntity.ok(Map.of("reply", fallbackReply));
        }

        List<ChatMessage> history = loadHistory(session);
        history.add(new ChatMessage("user", userMessage.trim()));

        try {
            String reply = deepSeekChatService.completeReply(history);
            history.add(new ChatMessage("assistant", reply));
            saveHistory(session, history);
            return ResponseEntity.ok(Map.of("reply", reply));
        } catch (DeepSeekApiException ex) {
            logger.error("AI chat request failed: status={}, message={}", ex.getStatus(), ex.getMessage(), ex);
            return ResponseEntity.status(ex.getStatus()).body(Map.of("reply", ex.getUserMessage()));
        } catch (Exception ex) {
            logger.error("Unexpected AI chat failure", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("reply", "Sorry, I'm having trouble right now. Please try again."));
        }
    }

    /**
     * Get user's bookings data for the AI assistant.
     */
    @PostMapping("/chat/my-bookings")
    public ResponseEntity<Map<String, Object>> getMyBookings() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not authenticated"));
        }

        List<Booking> bookings = bookingRepository.findByUser_IdOrderByBookedAtDesc(user.getId());
        List<Map<String, Object>> bookingData = new ArrayList<>();

        for (Booking b : bookings) {
            Map<String, Object> data = new HashMap<>();
            data.put("reference", b.getBookingReference());
            data.put("status", b.getStatus());
            data.put("totalPrice", b.getTotalPrice());
            data.put("bookedAt", b.getBookedAt() != null ? b.getBookedAt().format(DT_FMT) : "N/A");

            List<Map<String, String>> flights = new ArrayList<>();
            for (BookingFlight bf : b.getBookingFlights()) {
                Flight f = bf.getFlight();
                if (f != null) {
                    Map<String, String> flightInfo = new HashMap<>();
                    flightInfo.put("flightNumber", f.getFlightNumber());
                    flightInfo.put("departure", f.getDepartureAirport() != null ? f.getDepartureAirport().getCity() : "N/A");
                    flightInfo.put("arrival", f.getArrivalAirport() != null ? f.getArrivalAirport().getCity() : "N/A");
                    flightInfo.put("departureTime", f.getDepartureTime() != null ? f.getDepartureTime().format(DT_FMT) : "N/A");
                    flightInfo.put("arrivalTime", f.getArrivalTime() != null ? f.getArrivalTime().format(DT_FMT) : "N/A");
                    flights.add(flightInfo);
                }
            }
            data.put("flights", flights);

            List<Map<String, String>> seats = new ArrayList<>();
            for (SeatReservation sr : b.getSeatReservations()) {
                if (sr.getSeat() != null) {
                    Map<String, String> seatInfo = new HashMap<>();
                    seatInfo.put("seatNumber", sr.getSeat().getSeatNumber());
                    seatInfo.put("class", sr.getSeat().getSeatClass());
                    seats.add(seatInfo);
                }
            }
            data.put("seats", seats);

            if (b.getPassenger() != null) {
                data.put("passenger", b.getPassenger().getFirstName() + " " + b.getPassenger().getLastName());
            }

            bookingData.add(data);
        }

        return ResponseEntity.ok(Map.of("bookings", bookingData, "count", bookingData.size()));
    }

    /**
     * Get flight details for the AI assistant.
     */
    @PostMapping("/chat/flight-details")
    public ResponseEntity<Map<String, Object>> getFlightDetails(@RequestBody Map<String, String> request) {
        String flightNumber = request.get("flightNumber");
        if (flightNumber == null || flightNumber.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Flight number required"));
        }

        Optional<Flight> flightOpt = flightRepository.findAll().stream()
            .filter(f -> f.getFlightNumber().equalsIgnoreCase(flightNumber.trim()))
            .findFirst();

        if (flightOpt.isEmpty()) {
            return ResponseEntity.ok(Map.of("error", "Flight not found"));
        }

        Flight f = flightOpt.get();
        Map<String, Object> data = new HashMap<>();
        data.put("flightNumber", f.getFlightNumber());
        data.put("airline", f.getAirline() != null ? f.getAirline().getName() : "N/A");
        data.put("departure", f.getDepartureAirport() != null ? f.getDepartureAirport().getCity() : "N/A");
        data.put("arrival", f.getArrivalAirport() != null ? f.getArrivalAirport().getCity() : "N/A");
        data.put("departureTime", f.getDepartureTime() != null ? f.getDepartureTime().format(DT_FMT) : "N/A");
        data.put("arrivalTime", f.getArrivalTime() != null ? f.getArrivalTime().format(DT_FMT) : "N/A");
        data.put("price", f.getPrice());
        data.put("availableSeats", f.getAvailableSeats());
        data.put("totalSeats", f.getTotalSeats());
        data.put("status", f.getStatus());

        return ResponseEntity.ok(data);
    }

    /**
     * Get admin statistics for the AI assistant (admin only).
     */
    @PostMapping("/chat/admin-stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not authenticated"));
        }
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Admin access required"));
        }

        try {
            Map<String, Object> stats = adminService.getDashboardStats();
            return ResponseEntity.ok(stats);
        } catch (Exception ex) {
            logger.error("Failed to get admin stats", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Failed to retrieve admin statistics"));
        }
    }

    /**
     * Get user info for the AI assistant.
     */
    @PostMapping("/chat/user-info")
    public ResponseEntity<Map<String, Object>> getUserInfo() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not authenticated"));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", user.getName());
        data.put("email", user.getEmail());
        data.put("role", user.getRole());
        data.put("memberSince", user.getCreatedAt() != null ? user.getCreatedAt().format(DT_FMT) : "N/A");

        long bookingCount = bookingRepository.findByUser_IdOrderByBookedAtDesc(user.getId()).size();
        data.put("totalBookings", bookingCount);

        return ResponseEntity.ok(data);
    }

    /**
     * Clear chat history.
     */
    @PostMapping("/chat/clear")
    public ResponseEntity<Map<String, String>> clearHistory(HttpSession session) {
        session.removeAttribute(SESSION_HISTORY_KEY);
        return ResponseEntity.ok(Map.of("reply", "Chat history cleared. How can I help you?"));
    }

    /**
     * Health-check endpoint for AI service.
     */
    @PostMapping("/chat/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> status = new HashMap<>();
        boolean configured = deepSeekChatService.isConfigured();
        status.put("configured", configured);
        status.put("provider", "BigModel (ZhiPu AI)");
        status.put("apiKeySource", deepSeekChatService.apiKeySource());
        status.put("apiKeyPrefix", deepSeekChatService.apiKeyPrefix());

        if (!configured) {
            status.put("status", "NOT_CONFIGURED");
            status.put("message", "API key not found. Set BIGMODEL_API_KEY environment variable or bigmodel.api.key in application.properties. The assistant will use built-in help responses until configured.");
            return ResponseEntity.ok(status);
        }

        long startTime = System.currentTimeMillis();
        try {
            List<ChatMessage> testHistory = new ArrayList<>();
            testHistory.add(new ChatMessage("user", "Say 'FlyNova AI is online' in one short sentence."));
            String reply = deepSeekChatService.completeReply(testHistory);
            long elapsed = System.currentTimeMillis() - startTime;

            status.put("status", "CONNECTED");
            status.put("testPromptSuccess", true);
            status.put("testResponse", reply);
            status.put("responseTimeMs", elapsed);
            status.put("message", "BigModel API is working correctly.");
            logger.info("[AI Health] Connected. Provider: BigModel, Response time: {}ms", elapsed);
            return ResponseEntity.ok(status);
        } catch (Exception ex) {
            long elapsed = System.currentTimeMillis() - startTime;
            status.put("status", "ERROR");
            status.put("testPromptSuccess", false);
            status.put("responseTimeMs", elapsed);
            status.put("error", ex.getMessage());
            status.put("errorType", ex.getClass().getSimpleName());
            logger.error("[AI Health] Test failed: {} ({}ms)", ex.getMessage(), elapsed, ex);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(status);
        }
    }

    private String getFallbackReply(String message) {
        String lower = message.toLowerCase();

        if (lower.contains("search") || lower.contains("find flight") || lower.contains("look for")) {
            return "**How to Search for Flights:**\n\n1. Go to the **Search Flights** page from the navigation bar\n2. Enter your **Departure City** (e.g., New York, London)\n3. Enter your **Arrival City** (e.g., Paris, Tokyo)\n4. Select your **Travel Date**\n5. Click **Search Flights**\n\nResults show both direct and connecting flights. You can sort by cheapest, fastest, or earliest departure.\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("book") && (lower.contains("flight") || lower.contains("ticket"))) {
            return "**How to Book a Flight:**\n\n1. **Search** for your desired route\n2. **Select** a flight from the results\n3. **Enter Passenger Details** (name, DOB, passport, etc.)\n4. **Choose Your Seat** on the interactive seat map\n5. **Review** your booking details\n6. **Complete Payment**\n7. Receive your **Booking Reference** (e.g., BK12345678)\n8. Download your **PDF Ticket**\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("check") && (lower.contains("in") || lower.contains("checkin"))) {
            return "**How to Check In Online:**\n\n1. Go to the **Check-In** page from the navigation bar\n2. Enter your **Booking Reference** (format: BKXXXXXXXX)\n3. Enter your **Last Name**\n4. Click **Check In**\n\nYour booking status will change to CHECKED_IN.\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("seat") || lower.contains("select") && lower.contains("seat")) {
            return "**How to Select a Seat:**\n\nDuring the booking process, you'll see an **interactive seat map** showing:\n- **Green** seats = Available (click to select)\n- **Gray/Red** seats = Already taken\n- Seats are color-coded by class: **Economy**, **Business**, **First Class**\n\nClick any available seat to select it.\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("cancel") || lower.contains("cancellation")) {
            return "**How to Cancel a Booking:**\n\nTo cancel a booking, please contact support or visit your bookings page. The AI Assistant can help guide you through the process, but cancellations require verification.\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("download") || lower.contains("ticket") || lower.contains("pdf")) {
            return "**How to Download Your Ticket:**\n\nAfter a successful booking, you can:\n1. Visit the **Confirmation Page**\n2. Click the **Download PDF Ticket** button\n3. The PDF includes: passenger name, flight number, route, date/time, seat number, and gate information\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("direct flight") || lower.contains("connecting flight")) {
            return "**Direct vs Connecting Flights:**\n\n- **Direct Flight:** Non-stop from departure to arrival. Duration is typically 8-12 hours. Marked with a green 'Direct' badge.\n- **Connecting Flight:** Involves 1 or 2 layovers at intermediate airports. Total travel time is 20-27 hours. These are often cheaper than direct flights.\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("my booking") || lower.contains("my flight") || lower.contains("booking reference")) {
            return "**Your Bookings:**\n\nTo view your bookings, please log in and use the **My Bookings** feature. Your booking reference typically starts with **BK** followed by 8 characters (e.g., BK12345678).\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
        }
        
        if (lower.contains("hello") || lower.contains("hi") || lower.contains("hey")) {
            return "Hello! Welcome to **FlyNova.com** ✈️. I'm your AI travel assistant. You can ask me about:\n\n- 🔍 Searching for flights\n- 📖 Booking a flight\n- 🪑 Selecting seats\n- ✅ Online check-in\n- 📄 Downloading tickets\n- ❌ Cancelling bookings\n- ℹ️ Direct vs Connecting flights\n\nHow can I help you today?";
        }

        return "Hello! I'm **FlyNova AI**. I can help you with flight search, booking, seat selection, check-in, and more.\n\nTry asking me:\n- \"How do I search for flights?\"\n- \"How do I book a flight?\"\n- \"How do I check in online?\"\n- \"What is a Direct Flight?\"\n- \"Show me my bookings\"\n\n_Note: For AI-powered responses, please set the BIGMODEL_API_KEY in application.properties._";
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        String email = auth.getName();
        return userRepository.findByEmail(email).orElse(null);
    }

    private List<ChatMessage> loadHistory(HttpSession session) {
        @SuppressWarnings("unchecked")
        List<ChatMessage> history = (List<ChatMessage>) session.getAttribute(SESSION_HISTORY_KEY);
        if (history == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(history);
    }

    private void saveHistory(HttpSession session, List<ChatMessage> history) {
        if (history.size() > MAX_HISTORY_MESSAGES) {
            history = new ArrayList<>(history.subList(history.size() - MAX_HISTORY_MESSAGES, history.size()));
        }
        session.setAttribute(SESSION_HISTORY_KEY, history);
    }
}