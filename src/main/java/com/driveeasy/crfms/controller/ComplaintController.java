package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Complaint;
import com.driveeasy.crfms.service.BookingService;
import com.driveeasy.crfms.service.RatingComplaintService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/complaints")
public class ComplaintController {

    private final RatingComplaintService ratingComplaintService;
    private final BookingService bookingService;

    public ComplaintController(
            RatingComplaintService ratingComplaintService,
            BookingService bookingService) {
        this.ratingComplaintService = ratingComplaintService;
        this.bookingService = bookingService;
    }

    @GetMapping
    public String myComplaints(Principal principal, Model model) {
        model.addAttribute("complaints", ratingComplaintService.getCustomerComplaints(principal.getName()));
        model.addAttribute("bookings", bookingService.getCustomerBookings(principal.getName()));
        model.addAttribute("manageMode", false);
        return "complaints";
    }

    @PostMapping("/submit")
    public String submitComplaint(
            @RequestParam(required = false) Long bookingId,
            @RequestParam String subject,
            @RequestParam String description,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            ratingComplaintService.submitComplaint(principal.getName(), bookingId, subject, description);
            redirectAttributes.addFlashAttribute("success", "Complaint submitted successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/complaints";
    }

    @GetMapping("/manage")
    public String manageComplaints(Model model) {
        model.addAttribute("complaints", ratingComplaintService.getAllComplaints());
        model.addAttribute("ratings", ratingComplaintService.getAllRatings());
        model.addAttribute("statuses", Complaint.ComplaintStatus.values());
        model.addAttribute("manageMode", true);
        return "complaints";
    }

    @PostMapping("/manage/{id}/respond")
    public String respondToComplaint(
            @PathVariable Long id,
            @RequestParam Complaint.ComplaintStatus status,
            @RequestParam String staffResponse,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            ratingComplaintService.respondToComplaint(id, status, staffResponse, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Complaint updated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/complaints/manage";
    }
}
