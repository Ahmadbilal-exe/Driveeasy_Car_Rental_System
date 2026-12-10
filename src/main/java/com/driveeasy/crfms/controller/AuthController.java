package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.UserRepository;
import com.driveeasy.crfms.service.BookingService;
import com.driveeasy.crfms.service.CustomerVerificationService;
import com.driveeasy.crfms.service.RegistrationService;
import com.driveeasy.crfms.service.RentalLifecycleService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final RegistrationService registrationService;
    private final UserRepository userRepository;
    private final BookingService bookingService;
    private final CustomerVerificationService verificationService;
    private final RentalLifecycleService rentalLifecycleService;

    public AuthController(
            RegistrationService registrationService,
            UserRepository userRepository,
            BookingService bookingService,
            CustomerVerificationService verificationService,
            RentalLifecycleService rentalLifecycleService) {
        this.registrationService = registrationService;
        this.userRepository = userRepository;
        this.bookingService = bookingService;
        this.verificationService = verificationService;
        this.rentalLifecycleService = rentalLifecycleService;
    }

    @GetMapping("/register")
    public String showRegisterPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String password,
            RedirectAttributes redirectAttributes) {

        try {
            registrationService.registerCustomer(fullName, email, phone, password);
            redirectAttributes.addFlashAttribute(
                    "success", "Account created successfully! Please login.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/login")
    public String showLoginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            Model model) {

        if (error != null) {
            model.addAttribute("error", "Invalid email/password or account deactivated.");
        }
        if (logout != null) {
            model.addAttribute("success", "You have logged out successfully.");
        }
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_BRANCH_STAFF"))) {
            return "redirect:/staff/dashboard";
        }
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FLEET_MANAGER"))) {
            return "redirect:/fleet/dashboard";
        }
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DRIVER"))) {
            return "redirect:/driver/dashboard";
        }

        String email = authentication.getName();
        User customer = userRepository.findByEmail(email).orElse(null);
        model.addAttribute("customer", customer);
        model.addAttribute("bookings", bookingService.getCustomerBookings(email));
        model.addAttribute("verification", verificationService.getByUserEmail(email).orElse(null));
        model.addAttribute("invoices", rentalLifecycleService.getCustomerInvoices(email));

        return "dashboard";
    }
}
