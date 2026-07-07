package com.flightsystem.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ChatbotPageController {
    @GetMapping("/chatbot")
    public String chatPage() {
        return "chatbot/chat";
    }
}