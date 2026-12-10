package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Booking;
import com.driveeasy.crfms.service.BranchService;
import com.driveeasy.crfms.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
public class ReportController {

    private final ReportService reportService;
    private final BranchService branchService;

    public ReportController(ReportService reportService, BranchService branchService) {
        this.reportService = reportService;
        this.branchService = branchService;
    }

    @GetMapping({"/admin/reports", "/fleet/reports"})
    public String showReports(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            Model model) {

        List<Booking> bookings = reportService.getFilteredBookingsReport(branchId, fromDate, toDate);
        double filteredRevenue = bookings.stream()
                .filter(b -> b.getStatus() != Booking.BookingStatus.CANCELLED)
                .mapToDouble(Booking::getTotalAmount)
                .sum();

        model.addAttribute("bookings", bookings);
        model.addAttribute("branches", branchService.getAllBranches());
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("filteredRevenue", filteredRevenue);
        model.addAttribute("adminStats", reportService.getAdminDashboardStats());
        return "reports";
    }

    @GetMapping({"/admin/reports/csv", "/fleet/reports/csv"})
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {

        List<Booking> bookings = reportService.getFilteredBookingsReport(branchId, fromDate, toDate);
        String csv = reportService.exportBookingsCsv(bookings);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"driveeasy-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes());
    }
}
