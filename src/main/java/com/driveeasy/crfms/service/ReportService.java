package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.*;
import com.driveeasy.crfms.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final CustomerVerificationRepository verificationRepository;
    private final MaintenanceService maintenanceService;

    public ReportService(
            UserRepository userRepository,
            BranchRepository branchRepository,
            VehicleRepository vehicleRepository,
            BookingRepository bookingRepository,
            InvoiceRepository invoiceRepository,
            CustomerVerificationRepository verificationRepository,
            MaintenanceService maintenanceService) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.invoiceRepository = invoiceRepository;
        this.verificationRepository = verificationRepository;
        this.maintenanceService = maintenanceService;
    }

    public Map<String, Object> getAdminDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        long totalUsers = userRepository.count();
        long totalBranches = branchRepository.count();
        List<Vehicle> activeVehicles = vehicleRepository.findAllActiveOrderByIdDesc();
        long totalVehicles = activeVehicles.size();
        long totalBookings = bookingRepository.count();
        long activeRentals = bookingRepository.countByStatus(Booking.BookingStatus.ACTIVE);
        long pendingBookings = bookingRepository.countByStatus(Booking.BookingStatus.PENDING);

        double invoiceRevenue = invoiceRepository.sumTotalRevenue();
        double confirmedRevenue = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.COMPLETED
                        || b.getStatus() == Booking.BookingStatus.ACTIVE
                        || b.getStatus() == Booking.BookingStatus.CONFIRMED)
                .mapToDouble(Booking::getTotalAmount)
                .sum();
        double revenue = invoiceRevenue > 0 ? invoiceRevenue : confirmedRevenue;

        long rentedOrBooked = activeVehicles.stream()
                .filter(v -> v.getStatus() == Vehicle.VehicleStatus.RENTED
                        || v.getStatus() == Vehicle.VehicleStatus.BOOKED)
                .count();
        double utilization = totalVehicles > 0 ? (rentedOrBooked * 100.0) / totalVehicles : 0.0;

        // Branch performance
        List<Booking> allBookings = bookingRepository.findAll();
        Map<String, Long> branchBookingCounts = allBookings.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getPickupBranch().getBranchName() + " (" + b.getPickupBranch().getCity() + ")",
                        Collectors.counting()));

        // Most rented vehicles
        Map<String, Long> vehicleRentCounts = allBookings.stream()
                .filter(b -> b.getStatus() != Booking.BookingStatus.CANCELLED)
                .collect(Collectors.groupingBy(
                        b -> b.getVehicle().getBrand() + " " + b.getVehicle().getModel()
                                + " [" + b.getVehicle().getRegistrationNumber() + "]",
                        Collectors.counting()));

        stats.put("totalUsers", totalUsers);
        stats.put("totalBranches", totalBranches);
        stats.put("totalVehicles", totalVehicles);
        stats.put("totalBookings", totalBookings);
        stats.put("activeRentals", activeRentals);
        stats.put("pendingBookings", pendingBookings);
        stats.put("revenue", revenue);
        stats.put("utilization", String.format("%.1f%%", utilization));
        stats.put("branchPerformance", branchBookingCounts);
        stats.put("mostRentedVehicles", vehicleRentCounts);
        return stats;
    }

    public Map<String, Object> getFleetDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        List<Vehicle> activeVehicles = vehicleRepository.findAllActiveOrderByIdDesc();
        stats.put("totalFleet", activeVehicles.size());
        stats.put("availableCount", activeVehicles.stream().filter(v -> v.getStatus() == Vehicle.VehicleStatus.AVAILABLE).count());
        stats.put("bookedCount", activeVehicles.stream().filter(v -> v.getStatus() == Vehicle.VehicleStatus.BOOKED).count());
        stats.put("rentedCount", activeVehicles.stream().filter(v -> v.getStatus() == Vehicle.VehicleStatus.RENTED).count());
        stats.put("maintenanceCount", activeVehicles.stream().filter(v -> v.getStatus() == Vehicle.VehicleStatus.UNDER_MAINTENANCE).count());
        stats.put("dueMaintenance", maintenanceService.getVehiclesDueForMaintenance());
        return stats;
    }

    public Map<String, Object> getStaffDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        stats.put("pendingBookings", bookingRepository.countByStatus(Booking.BookingStatus.PENDING));
        stats.put("activeRentals", bookingRepository.countByStatus(Booking.BookingStatus.ACTIVE));
        stats.put("todaysPickups", bookingRepository.findTodaysPickups(today));
        stats.put("todaysReturns", bookingRepository.findTodaysReturns(today));
        stats.put("pendingVerifications", verificationRepository.countByStatus(
                CustomerVerification.VerificationStatus.PENDING));
        return stats;
    }

    public List<Booking> getFilteredBookingsReport(Long branchId, LocalDate fromDate, LocalDate toDate) {
        return bookingRepository.findForReport(branchId, fromDate, toDate);
    }

    public String exportBookingsCsv(List<Booking> bookings) {
        StringBuilder sb = new StringBuilder();
        sb.append("Booking ID,Customer,Email,Vehicle,Registration,Pickup Branch,Return Branch,Pickup Date,Return Date,With Driver,Total Amount (PKR),Deposit Status,Status\n");
        for (Booking b : bookings) {
            sb.append(b.getId()).append(',')
              .append(csvEscape(b.getCustomer().getFullName())).append(',')
              .append(csvEscape(b.getCustomer().getEmail())).append(',')
              .append(csvEscape(b.getVehicle().getBrand() + " " + b.getVehicle().getModel())).append(',')
              .append(csvEscape(b.getVehicle().getRegistrationNumber())).append(',')
              .append(csvEscape(b.getPickupBranch().getBranchName())).append(',')
              .append(csvEscape(b.getReturnBranch().getBranchName())).append(',')
              .append(b.getPickupDate()).append(',')
              .append(b.getReturnDate()).append(',')
              .append(b.isWithDriver() ? "Yes" : "No").append(',')
              .append(String.format("%.2f", b.getTotalAmount())).append(',')
              .append(b.getDepositStatus().name()).append(',')
              .append(b.getStatus().name()).append('\n');
        }
        return sb.toString();
    }

    private String csvEscape(String val) {
        if (val == null) return "";
        String cleaned = val.replace("\"", "\"\"");
        if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains("\n")) {
            return "\"" + cleaned + "\"";
        }
        return cleaned;
    }
}
