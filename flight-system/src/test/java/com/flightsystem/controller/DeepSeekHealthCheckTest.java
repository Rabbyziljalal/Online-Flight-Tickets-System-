package com.flightsystem.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

import static org.hamcrest.Matchers.containsString;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

@SpringBootTest(properties = {
    "deepseek.api.key=test-key-for-health-check",
    "deepseek.api.timeout-ms=5000"
})
@AutoConfigureMockMvc
class DeepSeekHealthCheckTest {
    private static HttpServer deepSeekServer;
    private static int deepSeekPort;

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("deepseek.api.base-url", () -> {
            ensureServerStarted();
            return "http://localhost:" + deepSeekPort;
        });
    }

    @BeforeAll
    static void startServer() {
        ensureServerStarted();
    }

    @AfterAll
    static void stopServer() {
        if (deepSeekServer != null) {
            deepSeekServer.stop(0);
        }
    }

    private static synchronized void ensureServerStarted() {
        if (deepSeekServer != null) {
            return;
        }

        try {
            deepSeekServer = HttpServer.create(new InetSocketAddress(0), 0);
            deepSeekPort = deepSeekServer.getAddress().getPort();
            deepSeekServer.createContext("/chat/completions", DeepSeekHealthCheckTest::handleChatCompletions);
            deepSeekServer.setExecutor(Executors.newSingleThreadExecutor());
            deepSeekServer.start();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to start DeepSeek mock server", ex);
        }
    }

    @Test
    void backendRunningAndServesLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Sign In")));
    }

    @Test
    void chatEndpointWorksWithHealthyDeepSeekResponse() throws Exception {
        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"hi\"}"))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {
                  "reply": "Hello! Welcome aboard. How can I assist you with flights, bookings, routes, or check-in today?"
                }
                """));
    }

    @Test
    void chatStreamEndpointReturnsJsonDeepSeekResponse() throws Exception {
        mockMvc.perform(post("/api/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"hi\"}"))
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {
                  "reply": "Hello! Welcome aboard. How can I assist you with flights, bookings, routes, or check-in today?"
                }
                """));
    }

    private static void handleChatCompletions(HttpExchange exchange) throws IOException {
        String requestBody = new String(exchange.getRequestBody().readAllBytes());
        boolean stream = requestBody.contains("\"stream\":true");
        String response = stream
            ? "data: {\"choices\":[{\"delta\":{\"content\":\"Hello! \"}}]}\n\n"
                + "data: {\"choices\":[{\"delta\":{\"content\":\"Welcome aboard. How can I assist you with flights, bookings, routes, or check-in today?\"}}]}\n\n"
                + "data: [DONE]\n\n"
            : """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "Hello! Welcome aboard. How can I assist you with flights, bookings, routes, or check-in today?"
                      }
                    }
                  ]
                }
                """;

        exchange.getResponseHeaders().add("Content-Type", stream ? "text/event-stream" : "application/json");
        exchange.sendResponseHeaders(200, 0);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(response.getBytes());
        }
    }
}