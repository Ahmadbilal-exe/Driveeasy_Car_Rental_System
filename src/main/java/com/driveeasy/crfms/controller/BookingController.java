package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Booking;
import com.driveeasy.crfms.entity.Payment;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.entity.Vehicle;
import com.driveeasy.crfms.repository.InvoiceRepository;
import com.driveeasy.crfms.repository.RatingRepository;
import com.driveeasy.crfms.repository.UserRepository;
import com.driveeasy.crfms.service.BookingService;
import com.driveeasy.crfms.service.CustomerVerificationService;
import com.driveeasy.crfms.service.RatingComplaintService;
import com.driveeasy.crfms.service.VehicleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final VehicleService vehicleService;
    private final UserRepository userRepository;
    private final CustomerVerificationService verificationService;
    private final RatingComplaintService ratingComplaintService;
    private final RatingRepository ratingRepository;
    private final InvoiceRepository invoiceRepository;

    public BookingController(
            BookingService bookingService,
            VehicleService vehicleService,
            UserRepository userRepository,
            CustomerVerificationService verificationService,
            RatingComplaintService ratingComplaintService,
            RatingRepository ratingRepository,
            InvoiceRepository invoiceRepository) {
        this.bookingService = bookingService;
        this.vehicleService = vehicleService;
        this.userRepository = userRepository;
        this.verificationService = verificationService;
        this.ratingComplaintService = ratingComplaintService;
        this.ratingRepository = ratingRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @GetMapping
    public String showBookingPage(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) LocalDate pickupDate,
            @RequestParam(required = false) LocalDate returnDate,
            @RequestParam(required = false, defaultValue = "false") boolean withDriver,
            Model model,
            Principal principal) {

        User customer = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));

        List<Vehicle> bookableVehicles = vehicleService.searchAvailableVehicles(
                null, null, null, null, null, null, null);
        List<Booking> bookings = bookingService.getCustomerBookings(principal.getName());

        Map<Long, Long> bookingInvoiceIds = new HashMap<>();
        Map<Long, Boolean> bookingRated = new HashMap<>();
        for (Booking b : bookings) {
            invoiceRepository.findByBookingId(b.getId())
                    .ifPresent(inv -> bookingInvoiceIds.put(b.getId(), inv.getId()));
            bookingRated.put(b.getId(), ratingRepository.existsByBookingId(b.getId()));
        }

        String selfDriveReason = verificationService.getSelfDriveIneligibilityReason(
                customer, pickupDate, returnDate);

        model.addAttribute("vehicles", bookableVehicles);
        model.addAttribute("branches", bookingService.getActiveBranches());
        model.addAttribute("bookings", bookings);
        model.addAttribute("bookingInvoiceIds", bookingInvoiceIds);
        model.addAttribute("bookingRated", bookingRated);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("selectedVehicleId", vehicleId);
        model.addAttribute("selectedPickupDate", pickupDate);
        model.addAttribute("selectedReturnDate", returnDate);
        model.addAttribute("selectedWithDriver", withDriver || selfDriveReason != null);
        model.addAttribute("selfDriveEligible", selfDriveReason == null);
        model.addAttribute("selfDriveReason", selfDriveReason);

        return "bookings";
    }

    @PostMapping("/create")
    public String createBooking(
            @RequestParam Long vehicleId,
            @RequestParam Long pickupBranchId,
            @RequestParam Long returnBranchId,
            @RequestParam LocalDate pickupDate,
            @RequestParam LocalDate returnDate,
            @RequestParam(defaultValue = "false") boolean withDriver,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            bookingService.createBooking(
                    principal.getName(),
                    vehicleId,
                    pickupBranchId,
                    returnBranchId,
                    pickupDate,
                    returnDate,
                    withDriver
            );
            redirectAttributes.addFlashAttribute(
                    "success", "Booking request submitted successfully! You can now pay the simulated security deposit.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/bookings";
    }

    @PostMapping("/deposit/{id}")
    public String payDeposit(
            @PathVariable Long id,
            @RequestParam(defaultValue = "SIMULATED_CARD") Payment.PaymentMethod paymentMethod,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            bookingService.paySimulatedDeposit(id, principal.getName(), paymentMethod);
            redirectAttributes.addFlashAttribute("success", "Simulated security deposit paid successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings";
    }

    @PostMapping("/cancel/{id}")
    public String cancelBooking(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            bookingService.cancelBooking(id, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Booking cancelled successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings";
    }

    @PostMapping("/rate/{id}")
    public String rateBooking(
            @PathVariable Long id,
            @RequestParam int score,
            @RequestParam(required = false) String feedback,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            ratingComplaintService.submitRating(id, principal.getName(), score, feedback);
            redirectAttributes.addFlashAttribute("success", "Thank you for rating your rental!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings";
    }
}
