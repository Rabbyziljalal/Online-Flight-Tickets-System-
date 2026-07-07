package com.flightsystem.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.io.PrintWriter;
import java.io.StringWriter;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BookingNotFoundException.class)
    public String handleBookingNotFound(BookingNotFoundException ex, Model model) {
        logger.error("BookingNotFoundException: {}", ex.getMessage(), ex);
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("errorTitle", "Booking Not Found");
        return "error";
    }

    @ExceptionHandler(InvalidBookingReferenceException.class)
    public String handleInvalidBookingReference(InvalidBookingReferenceException ex, Model model) {
        model.addAttribute("statusCode", 400);
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("errorTitle", "Invalid Booking Reference");
        return "error";
    }

    @ExceptionHandler(MissingBookingDataException.class)
    public String handleMissingBookingData(MissingBookingDataException ex, Model model) {
        model.addAttribute("statusCode", 422);
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("errorTitle", "Incomplete Booking Data");
        return "error";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public String handleIllegalArgument(IllegalArgumentException ex, Model model) {
        model.addAttribute("statusCode", 400);
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("errorTitle", "Invalid Request");
        return "error";
    }

    @ExceptionHandler(IllegalStateException.class)
    public String handleIllegalState(IllegalStateException ex, Model model) {
        model.addAttribute("statusCode", 409);
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("errorTitle", "Request Conflict");
        return "error";
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public String handleNotFound(NoHandlerFoundException ex, Model model) {
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorMessage", "The page you are looking for does not exist. Please check the URL or return to the home page.");
        model.addAttribute("errorTitle", "Page Not Found");
        return "error";
    }

    @ExceptionHandler(Exception.class)
    public String handleGenericException(Exception ex, Model model) {
        logger.error("Unexpected exception in API: {}", ex.getMessage(), ex);
        model.addAttribute("statusCode", 500);
        model.addAttribute("errorMessage", "Sorry, we could not process your request right now. Please try again later.");
        model.addAttribute("errorTitle", "Unexpected Error");
        return "error";
    }
}
