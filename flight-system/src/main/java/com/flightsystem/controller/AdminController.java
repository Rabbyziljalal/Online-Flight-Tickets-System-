package com.flightsystem.controller;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.flightsystem.model.Booking;
import com.flightsystem.model.Flight;
import com.flightsystem.model.User;
import com.flightsystem.service.AdminService;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // ═══ Dashboard ═══

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("stats", adminService.getDashboardStats());
        return "admin/dashboard";
    }

    // ═══ Users ═══

    @GetMapping("/users")
    public String users(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        Model model
    ) {
        Page<User> userPage = adminService.getAllUsers(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        model.addAttribute("users", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("totalElements", userPage.getTotalElements());
        return "admin/users";
    }

    @GetMapping("/users/{id}")
    public String userDetail(@PathVariable Long id, Model model) {
        Optional<User> user = adminService.getUserById(id);
        if (user.isEmpty()) {
            return "redirect:/admin/users";
        }
        model.addAttribute("user", user.get());
        return "admin/user-detail";
    }

    @PostMapping("/users/{id}/role")
    public String updateUserRole(
        @PathVariable Long id,
        @RequestParam String role,
        RedirectAttributes redirectAttributes
    ) {
        adminService.updateUserRole(id, role);
        redirectAttributes.addFlashAttribute("success", "User role updated successfully.");
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.deleteUser(id);
        redirectAttributes.addFlashAttribute("success", "User deleted successfully.");
        return "redirect:/admin/users";
    }

    // ═══ Bookings ═══

    @GetMapping("/bookings")
    public String bookings(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String status,
        Model model
    ) {
        Page<Booking> bookingPage = adminService.getAllBookings(PageRequest.of(page, size, Sort.by("bookedAt").descending()));
        model.addAttribute("bookings", bookingPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookingPage.getTotalPages());
        model.addAttribute("totalElements", bookingPage.getTotalElements());
        model.addAttribute("filterStatus", status);
        return "admin/bookings";
    }

    @GetMapping("/bookings/{id}")
    public String bookingDetail(@PathVariable Long id, Model model) {
        Optional<Booking> booking = adminService.getBookingById(id);
        if (booking.isEmpty()) {
            return "redirect:/admin/bookings";
        }
        model.addAttribute("booking", booking.get());
        return "admin/booking-detail";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.cancelBooking(id);
        redirectAttributes.addFlashAttribute("success", "Booking cancelled successfully.");
        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/bookings/{id}/restore")
    public String restoreBooking(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.restoreBooking(id);
        redirectAttributes.addFlashAttribute("success", "Booking restored successfully.");
        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/bookings/{id}/delete")
    public String deleteBooking(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.deleteBooking(id);
        redirectAttributes.addFlashAttribute("success", "Booking deleted successfully.");
        return "redirect:/admin/bookings";
    }

    // ═══ Flights ═══

    @GetMapping("/flights")
    public String flights(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        Model model
    ) {
        Page<Flight> flightPage = adminService.getAllFlights(PageRequest.of(page, size, Sort.by("departureTime").descending()));
        model.addAttribute("flights", flightPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", flightPage.getTotalPages());
        model.addAttribute("totalElements", flightPage.getTotalElements());
        return "admin/flights";
    }

    @GetMapping("/flights/{id}")
    public String flightDetail(@PathVariable Long id, Model model) {
        Optional<Flight> flight = adminService.getFlightById(id);
        if (flight.isEmpty()) {
            return "redirect:/admin/flights";
        }
        model.addAttribute("flight", flight.get());
        return "admin/flight-detail";
    }

    @PostMapping("/flights/{id}/delete")
    public String deleteFlight(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.deleteFlight(id);
        redirectAttributes.addFlashAttribute("success", "Flight deleted successfully.");
        return "redirect:/admin/flights";
    }
}