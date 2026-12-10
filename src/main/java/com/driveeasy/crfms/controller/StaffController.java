package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Booking;
import com.driveeasy.crfms.entity.CustomerVerification;
import com.driveeasy.crfms.entity.DriverAssignment;
import com.driveeasy.crfms.entity.Invoice;
import com.driveeasy.crfms.entity.RentalAgreement;
import com.driveeasy.crfms.repository.BookingRepository;
import com.driveeasy.crfms.repository.DriverAssignmentRepository;
import com.driveeasy.crfms.repository.InvoiceRepository;
import com.driveeasy.crfms.service.BookingService;
import com.driveeasy.crfms.service.CustomerVerificationService;
import com.driveeasy.crfms.service.DriverAssignmentService;
import com.driveeasy.crfms.service.RentalLifecycleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final DriverAssignmentService driverAssignmentService;
    private final DriverAssignmentRepository assignmentRepository;
    private final CustomerVerificationService verificationService;
    private final RentalLifecycleService rentalLifecycleService;
    private final InvoiceRepository invoiceRepository;

    public StaffController(
            BookingRepository bookingRepository,
            BookingService bookingService,
            DriverAssignmentService driverAssignmentService,
            DriverAssignmentRepository assignmentRepository,
            CustomerVerificationService verificationService,
            RentalLifecycleService rentalLifecycleService,
            InvoiceRepository invoiceRepository) {
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.driverAssignmentService = driverAssignmentService;
        this.assignmentRepository = assignmentRepository;
        this.verificationService = verificationService;
        this.rentalLifecycleService = rentalLifecycleService;
        this.invoiceRepository = invoiceRepository;
    }

    @GetMapping("/bookings")
    public String showBookings(Model model) {
        List<Booking> bookings = bookingRepository.findAllByOrderByIdDesc();
        Map<Long, DriverAssignment> assignments = new HashMap<>();
        Map<Long, Long> invoiceIds = new HashMap<>();
        for (Booking b : bookings) {
            assignmentRepository.findByBookingId(b.getId())
                    .ifPresent(da -> assignments.put(b.getId(), da));
            invoiceRepository.findByBookingId(b.getId())
                    .ifPresent(inv -> invoiceIds.put(b.getId(), inv.getId()));
        }

        model.addAttribute("bookings", bookings);
        model.addAttribute("drivers", driverAssignmentService.getActiveDrivers());
        model.addAttribute("assignments", assignments);
        model.addAttribute("invoiceIds", invoiceIds);
        return "staff-bookings";
    }

    @PostMapping("/approve/{id}")
    public String approveBooking(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            bookingService.approveBooking(id);
            redirectAttributes.addFlashAttribute("success", "Booking approved successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @PostMapping("/reject/{id}")
    public String rejectBooking(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            RedirectAttributes redirectAttributes) {
        try {
            bookingService.rejectBooking(id, reason);
            redirectAttributes.addFlashAttribute("success", "Booking rejected successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @PostMapping("/status/{id}")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {
        try {
            bookingService.updateBookingStatus(id, Booking.BookingStatus.valueOf(status));
            redirectAttributes.addFlashAttribute("success", "Booking status updated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @PostMapping("/assign-driver/{bookingId}")
    public String assignDriver(
            @PathVariable Long bookingId,
            @RequestParam Long driverId,
            @RequestParam(required = false) String notes,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            driverAssignmentService.assignDriver(bookingId, driverId, principal.getName(), notes);
            redirectAttributes.addFlashAttribute("success", "Driver assigned successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @GetMapping("/verifications")
    public String showVerifications(Model model) {
        model.addAttribute("verifications", verificationService.getAllVerifications());
        return "staff-verifications";
    }

    @PostMapping("/verifications/{id}/review")
    public String reviewVerification(
            @PathVariable Long id,
            @RequestParam CustomerVerification.VerificationStatus decision,
            @RequestParam(required = false) String rejectionReason,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            verificationService.reviewVerification(id, decision, rejectionReason, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Verification status updated to " + decision.name() + ".");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/verifications";
    }

    @GetMapping("/pickup/{bookingId}")
    public String showPickupForm(@PathVariable Long bookingId, Model model, RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            redirectAttributes.addFlashAttribute("error", "Booking not found.");
            return "redirect:/staff/bookings";
        }
        model.addAttribute("booking", booking);
        model.addAttribute("now", LocalDateTime.now().withSecond(0).withNano(0));
        return "staff-pickup";
    }

    @PostMapping("/pickup/{bookingId}")
    public String processPickup(
            @PathVariable Long bookingId,
            @RequestParam LocalDateTime pickupDateTime,
            @RequestParam int startingOdometer,
            @RequestParam int fuelLevelPercent,
            @RequestParam(required = false) String damageNotes,
            @RequestParam(defaultValue = "false") boolean customerAcknowledged,
            @RequestParam(required = false) MultipartFile photo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            RentalAgreement agreement = rentalLifecycleService.processPickup(
                    bookingId, pickupDateTime, startingOdometer, fuelLevelPercent,
                    damageNotes, customerAcknowledged, photo, principal.getName());
            redirectAttributes.addFlashAttribute(
                    "success", "Pickup recorded! Rental Agreement " + agreement.getAgreementNumber() + " generated.");
            return "redirect:/invoices/agreement/" + bookingId;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/staff/pickup/" + bookingId;
        }
    }

    @GetMapping("/return/{bookingId}")
    public String showReturnForm(@PathVariable Long bookingId, Model model, RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            redirectAttributes.addFlashAttribute("error", "Booking not found.");
            return "redirect:/staff/bookings";
        }
        model.addAttribute("booking", booking);
        model.addAttribute("now", LocalDateTime.now().withSecond(0).withNano(0));
        return "staff-return";
    }

    @PostMapping("/return/{bookingId}")
    public String processReturn(
            @PathVariable Long bookingId,
            @RequestParam LocalDateTime returnDateTime,
            @RequestParam int endingOdometer,
            @RequestParam int fuelLevelPercent,
            @RequestParam(required = false) String newDamageNotes,
            @RequestParam(defaultValue = "0") double damageCharge,
            @RequestParam(defaultValue = "PASSED_RETURN") String inspectionResult,
            @RequestParam(required = false) MultipartFile photo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Invoice invoice = rentalLifecycleService.processReturn(
                    bookingId, returnDateTime, endingOdometer, fuelLevelPercent,
                    newDamageNotes, damageCharge, inspectionResult, photo, principal.getName());
            redirectAttributes.addFlashAttribute(
                    "success", "Vehicle returned and Invoice " + invoice.getInvoiceNumber() + " generated!");
            return "redirect:/invoices/" + invoice.getId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/staff/return/" + bookingId;
        }
    }
}
