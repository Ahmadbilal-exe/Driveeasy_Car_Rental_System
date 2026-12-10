package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.DriverAssignment;
import com.driveeasy.crfms.service.DriverAssignmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/driver")
public class DriverController {

    private final DriverAssignmentService assignmentService;

    public DriverController(DriverAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        List<DriverAssignment> trips = assignmentService.getDriverTrips(principal.getName());
        long upcomingCount = trips.stream().filter(t -> t.getStatus() == DriverAssignment.TripStatus.ASSIGNED).count();
        long activeCount = trips.stream().filter(t -> t.getStatus() == DriverAssignment.TripStatus.PICKED_UP
                || t.getStatus() == DriverAssignment.TripStatus.IN_PROGRESS).count();
        long completedCount = trips.stream().filter(t -> t.getStatus() == DriverAssignment.TripStatus.COMPLETED).count();

        model.addAttribute("trips", trips);
        model.addAttribute("totalTrips", trips.size());
        model.addAttribute("upcomingCount", upcomingCount);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("statuses", DriverAssignment.TripStatus.values());
        return "driver-dashboard";
    }

    @PostMapping("/trips/{id}/status")
    public String updateTripStatus(
            @PathVariable Long id,
            @RequestParam DriverAssignment.TripStatus status,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            assignmentService.updateTripStatus(id, status, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Trip status updated to " + status.name() + ".");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/driver/dashboard";
    }
}
