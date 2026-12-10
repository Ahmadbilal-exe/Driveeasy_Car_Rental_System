package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Branch;
import com.driveeasy.crfms.entity.Vehicle;
import com.driveeasy.crfms.service.BranchService;
import com.driveeasy.crfms.service.VehicleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final VehicleService vehicleService;
    private final BranchService branchService;

    public HomeController(VehicleService vehicleService, BranchService branchService) {
        this.vehicleService = vehicleService;
        this.branchService = branchService;
    }

    @GetMapping("/")
    public String landingPage(Model model) {
        List<Vehicle> featured = vehicleService.searchAvailableVehicles(null, null, null, null, null, null, null)
                .stream().limit(6).collect(Collectors.toList());
        model.addAttribute("featuredVehicles", featured);
        model.addAttribute("branches", branchService.getActiveBranches());
        return "index";
    }

    @GetMapping("/search")
    public String searchVehicles(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Long pickupBranchId,
            @RequestParam(required = false) Long returnBranchId,
            @RequestParam(required = false) LocalDate pickupDate,
            @RequestParam(required = false) LocalDate returnDate,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String transmission,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false, defaultValue = "false") boolean withDriver,
            Model model) {

        String dateError = null;
        if (pickupDate != null && returnDate != null && !returnDate.isAfter(pickupDate)) {
            dateError = "Return date must be after pickup date.";
        }

        List<Vehicle> results = dateError == null
                ? vehicleService.searchAvailableVehicles(
                        city, pickupBranchId, pickupDate, returnDate, category, transmission, maxPrice)
                : List.of();

        List<Branch> branches = branchService.getActiveBranches();
        List<String> cities = branches.stream()
                .map(Branch::getCity)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        model.addAttribute("vehicles", results);
        model.addAttribute("branches", branches);
        model.addAttribute("cities", cities);
        model.addAttribute("city", city);
        model.addAttribute("pickupBranchId", pickupBranchId);
        model.addAttribute("returnBranchId", returnBranchId);
        model.addAttribute("pickupDate", pickupDate);
        model.addAttribute("returnDate", returnDate);
        model.addAttribute("category", category);
        model.addAttribute("transmission", transmission);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("withDriver", withDriver);
        model.addAttribute("dateError", dateError);
        model.addAttribute("today", LocalDate.now());

        return "search";
    }
}
