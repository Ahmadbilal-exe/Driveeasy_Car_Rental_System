package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String listNotifications(Principal principal, Model model) {
        model.addAttribute("notifications", notificationService.getUserNotifications(principal.getName()));
        return "notifications";
    }

    @PostMapping("/read/{id}")
    public String markRead(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            notificationService.markAsRead(id, principal.getName());
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllRead(Principal principal) {
        notificationService.markAllAsRead(principal.getName());
        return "redirect:/notifications";
    }
}
