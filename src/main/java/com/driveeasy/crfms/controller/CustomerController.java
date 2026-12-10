package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.UserRepository;
import com.driveeasy.crfms.service.CustomerVerificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    private final UserRepository userRepository;
    private final CustomerVerificationService verificationService;

    public CustomerController(UserRepository userRepository, CustomerVerificationService verificationService) {
        this.userRepository = userRepository;
        this.verificationService = verificationService;
    }

    @GetMapping("/profile")
    public String showProfile(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        model.addAttribute("user", user);
        model.addAttribute("verification", verificationService.getByUserEmail(principal.getName()).orElse(null));
        return "customer-profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(
            @RequestParam String fullName,
            @RequestParam String phone,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        if (fullName == null || fullName.trim().length() < 2) {
            redirectAttributes.addFlashAttribute("error", "Full name must be at least 2 characters.");
            return "redirect:/customer/profile";
        }
        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : "");
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("success", "Profile updated successfully.");
        return "redirect:/customer/profile";
    }

    @GetMapping("/verification")
    public String showVerification(Principal principal, Model model) {
        model.addAttribute("verification", verificationService.getByUserEmail(principal.getName()).orElse(null));
        return "customer-verification";
    }

    @PostMapping("/verification")
    public String submitVerification(
            @RequestParam LocalDate dateOfBirth,
            @RequestParam String cnicNumber,
            @RequestParam String drivingLicenseNumber,
            @RequestParam LocalDate licenseExpiryDate,
            @RequestParam(required = false) MultipartFile cnicFile,
            @RequestParam(required = false) MultipartFile licenseFile,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            verificationService.submitVerification(
                    principal.getName(), dateOfBirth, cnicNumber,
                    drivingLicenseNumber, licenseExpiryDate, cnicFile, licenseFile);
            redirectAttributes.addFlashAttribute(
                    "success", "Verification documents submitted! Staff will review them shortly.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/customer/verification";
    }
}
