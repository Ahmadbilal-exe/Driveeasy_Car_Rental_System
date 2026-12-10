package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.service.AdminService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin/accounts")
public class AdminAccountController {

    private final AdminService adminService;

    public AdminAccountController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public String showAccounts(Model model) {
        model.addAttribute("users", adminService.getAllUsers());
        model.addAttribute("roles", new User.Role[]{
                User.Role.BRANCH_STAFF,
                User.Role.DRIVER,
                User.Role.FLEET_MANAGER,
                User.Role.ADMIN
        });
        return "admin-accounts";
    }

    @PostMapping("/create")
    public String createAccount(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String password,
            @RequestParam User.Role role,
            RedirectAttributes redirectAttributes) {

        try {
            adminService.createStaffAccount(fullName, email, phone, password, role);
            redirectAttributes.addFlashAttribute("success", "Account created successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/toggle/{id}")
    public String toggleStatus(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.toggleAccountStatus(id, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Account status updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/accounts";
    }
}
