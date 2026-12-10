package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Branch;
import com.driveeasy.crfms.service.BranchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    public String showBranches(Model model) {
        model.addAttribute("branches", branchService.getAllBranches());
        return "branches";
    }

    @PostMapping("/add")
    public String addBranch(
            @RequestParam String branchName,
            @RequestParam String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String phone,
            RedirectAttributes redirectAttributes) {

        try {
            Branch branch = new Branch();
            branch.setBranchName(branchName);
            branch.setCity(city);
            branch.setAddress(address);
            branch.setPhone(phone);
            branchService.addBranch(branch);
            redirectAttributes.addFlashAttribute("success", "Branch added successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/branches";
    }

    @PostMapping("/update/{id}")
    public String updateBranch(
            @PathVariable Long id,
            @RequestParam String branchName,
            @RequestParam String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String phone,
            @RequestParam(defaultValue = "true") boolean active,
            RedirectAttributes redirectAttributes) {

        try {
            branchService.updateBranch(id, branchName, city, address, phone, active);
            redirectAttributes.addFlashAttribute("success", "Branch updated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/branches";
    }

    @PostMapping("/deactivate/{id}")
    public String deactivateBranch(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            branchService.deleteBranch(id);
            redirectAttributes.addFlashAttribute("success", "Branch deactivated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/branches";
    }

    @PostMapping("/toggle/{id}")
    public String toggleBranch(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            branchService.toggleBranchStatus(id);
            redirectAttributes.addFlashAttribute("success", "Branch status updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/branches";
    }
}
