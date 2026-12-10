package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Invoice;
import com.driveeasy.crfms.entity.RentalAgreement;
import com.driveeasy.crfms.entity.RentalInspection;
import com.driveeasy.crfms.repository.RentalInspectionRepository;
import com.driveeasy.crfms.service.RentalLifecycleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/invoices")
public class InvoiceController {

    private final RentalLifecycleService rentalLifecycleService;
    private final RentalInspectionRepository inspectionRepository;

    public InvoiceController(
            RentalLifecycleService rentalLifecycleService,
            RentalInspectionRepository inspectionRepository) {
        this.rentalLifecycleService = rentalLifecycleService;
        this.inspectionRepository = inspectionRepository;
    }

    @GetMapping("/{id}")
    public String viewInvoice(@PathVariable Long id, Principal principal, Model model) {
        Invoice invoice = rentalLifecycleService.getInvoiceForUser(id, principal.getName());
        List<RentalInspection> inspections = inspectionRepository.findByBookingId(invoice.getBooking().getId());
        model.addAttribute("invoice", invoice);
        model.addAttribute("inspections", inspections);
        return "invoice";
    }

    @GetMapping("/agreement/{bookingId}")
    public String viewAgreement(@PathVariable Long bookingId, Principal principal, Model model) {
        RentalAgreement agreement = rentalLifecycleService.getAgreementForUser(bookingId, principal.getName());
        RentalInspection pickupInspection = inspectionRepository
                .findByBookingIdAndInspectionType(bookingId, RentalInspection.InspectionType.PICKUP)
                .orElse(null);
        model.addAttribute("agreement", agreement);
        model.addAttribute("pickupInspection", pickupInspection);
        return "rental-agreement";
    }
}
