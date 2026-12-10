package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.*;
import com.driveeasy.crfms.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerVerificationService verificationService;
    private final NotificationService notificationService;

    @Value("${app.pricing.driver-daily-fee:2000}")
    private double driverDailyFee;

    @Value("${app.pricing.different-branch-fee:2000}")
    private double differentBranchFee;

    @Value("${app.pricing.security-deposit:10000}")
    private double securityDepositAmount;

    public BookingService(
            BookingRepository bookingRepository,
            VehicleRepository vehicleRepository,
            BranchRepository branchRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            CustomerVerificationService verificationService,
            NotificationService notificationService) {

        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.verificationService = verificationService;
        this.notificationService = notificationService;
    }

    public List<Vehicle> getAvailableVehicles() {
        return vehicleRepository.findByStatus(Vehicle.VehicleStatus.AVAILABLE);
    }

    public List<Branch> getActiveBranches() {
        return branchRepository.findByActiveTrue();
    }

    public List<Booking> getCustomerBookings(String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        return bookingRepository.findByCustomerIdOrderByIdDesc(customer.getId());
    }

    public Booking getBookingForCustomer(Long bookingId, String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("Access denied to this booking.");
        }
        return booking;
    }

    public PriceBreakdown calculatePriceBreakdown(
            Vehicle vehicle,
            Long pickupBranchId,
            Long returnBranchId,
            LocalDate pickupDate,
            LocalDate returnDate,
            boolean withDriver) {

        long days = ChronoUnit.DAYS.between(pickupDate, returnDate);
        double base = days * vehicle.getDailyRate();
        double branchFee = !pickupBranchId.equals(returnBranchId) ? differentBranchFee : 0.0;
        double driverFee = withDriver ? days * driverDailyFee : 0.0;
        double total = base + branchFee + driverFee;
        return new PriceBreakdown(days, base, driverFee, branchFee, securityDepositAmount, total);
    }

    public record PriceBreakdown(
            long days,
            double baseAmount,
            double driverFee,
            double branchFee,
            double securityDeposit,
            double totalAmount) {
    }

    @Transactional
    public Booking createBooking(
            String email,
            Long vehicleId,
            Long pickupBranchId,
            Long returnBranchId,
            LocalDate pickupDate,
            LocalDate returnDate,
            boolean withDriver) {

        if (pickupDate == null || returnDate == null || !returnDate.isAfter(pickupDate)) {
            throw new IllegalArgumentException("Return date must be after pickup date.");
        }
        if (pickupDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Pickup date cannot be in the past.");
        }

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));

        if (customer.getRole() != User.Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customers can create bookings.");
        }

        if (!withDriver) {
            String ineligibilityReason = verificationService.getSelfDriveIneligibilityReason(
                    customer, pickupDate, returnDate);
            if (ineligibilityReason != null) {
                throw new IllegalArgumentException(ineligibilityReason);
            }
        }

        // Acquire pessimistic write lock on vehicle to prevent simultaneous overlapping bookings
        Vehicle vehicle = vehicleRepository.findWithLockById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));

        if (!vehicle.isActive() || vehicle.getStatus() == Vehicle.VehicleStatus.UNDER_MAINTENANCE) {
            throw new IllegalArgumentException("This vehicle is currently under maintenance or inactive.");
        }

        Branch pickupBranch = branchRepository.findById(pickupBranchId)
                .orElseThrow(() -> new IllegalArgumentException("Pickup branch not found."));
        Branch returnBranch = branchRepository.findById(returnBranchId)
                .orElseThrow(() -> new IllegalArgumentException("Return branch not found."));

        if (!pickupBranch.isActive() || !returnBranch.isActive()) {
            throw new IllegalArgumentException("Selected branch is inactive.");
        }
        if (!vehicle.getBranch().getId().equals(pickupBranchId)) {
            throw new IllegalArgumentException("Vehicle does not belong to the selected pickup branch.");
        }

        if (bookingRepository.hasOverlappingBooking(vehicleId, pickupDate, returnDate)) {
            throw new IllegalArgumentException("Vehicle is already booked for these dates.");
        }

        PriceBreakdown breakdown = calculatePriceBreakdown(
                vehicle, pickupBranchId, returnBranchId, pickupDate, returnDate, withDriver);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setPickupBranch(pickupBranch);
        booking.setReturnBranch(returnBranch);
        booking.setPickupDate(pickupDate);
        booking.setReturnDate(returnDate);
        booking.setWithDriver(withDriver);
        booking.setBaseAmount(breakdown.baseAmount());
        booking.setDriverFee(breakdown.driverFee());
        booking.setBranchFee(breakdown.branchFee());
        booking.setSecurityDeposit(breakdown.securityDeposit());
        booking.setTotalAmount(breakdown.totalAmount());
        booking.setDepositStatus(Booking.DepositStatus.PENDING);
        booking.setStatus(Booking.BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);

        notificationService.notifyUser(
                customer,
                "Booking Submitted (#" + saved.getId() + ")",
                "Your booking for " + vehicle.getBrand() + " " + vehicle.getModel()
                        + " (" + pickupDate + " to " + returnDate + ") is pending staff approval.",
                "BOOKING",
                saved.getId()
        );
        notificationService.notifyRole(
                User.Role.BRANCH_STAFF,
                "New Booking Request (#" + saved.getId() + ")",
                customer.getFullName() + " requested " + vehicle.getBrand() + " " + vehicle.getModel()
                        + " from " + pickupDate + " to " + returnDate + ".",
                "BOOKING",
                saved.getId()
        );

        return saved;
    }

    @Transactional
    public void paySimulatedDeposit(Long bookingId, String email, Payment.PaymentMethod method) {
        Booking booking = getBookingForCustomer(bookingId, email);
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED
                || booking.getStatus() == Booking.BookingStatus.COMPLETED) {
            throw new IllegalArgumentException("Cannot pay deposit for a cancelled or completed booking.");
        }
        if (booking.getDepositStatus() == Booking.DepositStatus.PAID) {
            throw new IllegalArgumentException("Security deposit has already been paid.");
        }

        double deposit = booking.getSecurityDeposit() != null ? booking.getSecurityDeposit() : securityDepositAmount;
        booking.setSecurityDeposit(deposit);
        booking.setDepositStatus(Booking.DepositStatus.PAID);
        bookingRepository.save(booking);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(deposit);
        payment.setPaymentType(Payment.PaymentType.SECURITY_DEPOSIT);
        payment.setPaymentMethod(method != null ? method : Payment.PaymentMethod.SIMULATED_CARD);
        payment.setStatus(Payment.PaymentStatus.COMPLETED);
        payment.setTransactionRef("DEP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        paymentRepository.save(payment);

        notificationService.notifyUser(
                booking.getCustomer(),
                "Deposit Received (#" + booking.getId() + ")",
                "Simulated security deposit of PKR " + String.format("%.0f", deposit) + " recorded (" + payment.getTransactionRef() + ").",
                "PAYMENT",
                booking.getId()
        );
    }

    @Transactional
    public void cancelBooking(Long bookingId, String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("You cannot cancel another customer's booking.");
        }
        if (booking.getStatus() != Booking.BookingStatus.PENDING &&
                booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException("Only pending or confirmed bookings can be cancelled.");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        if (booking.getDepositStatus() == Booking.DepositStatus.PAID) {
            booking.setDepositStatus(Booking.DepositStatus.REFUNDED);
            Payment refund = new Payment();
            refund.setBooking(booking);
            refund.setAmount(booking.getSecurityDeposit() != null ? booking.getSecurityDeposit() : securityDepositAmount);
            refund.setPaymentType(Payment.PaymentType.REFUND);
            refund.setPaymentMethod(Payment.PaymentMethod.SIMULATED_CARD);
            refund.setStatus(Payment.PaymentStatus.REFUNDED);
            refund.setTransactionRef("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            paymentRepository.save(refund);
        }
        bookingRepository.save(booking);

        notificationService.notifyUser(
                customer,
                "Booking Cancelled (#" + booking.getId() + ")",
                "Your booking #" + booking.getId() + " has been cancelled.",
                "BOOKING",
                booking.getId()
        );
    }

    @Transactional
    public void approveBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            throw new IllegalArgumentException("Only pending bookings can be approved.");
        }

        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        notificationService.notifyUser(
                booking.getCustomer(),
                "Booking Approved (#" + booking.getId() + ")",
                "Great news! Your booking #" + booking.getId() + " has been confirmed.",
                "BOOKING",
                booking.getId()
        );
    }

    @Transactional
    public void rejectBooking(Long bookingId) {
        rejectBooking(bookingId, null);
    }

    @Transactional
    public void rejectBooking(Long bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            throw new IllegalArgumentException("Only pending bookings can be rejected.");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        booking.setRejectionReason(reason != null && !reason.isBlank() ? reason.trim() : "Rejected by branch staff");
        bookingRepository.save(booking);

        notificationService.notifyUser(
                booking.getCustomer(),
                "Booking Rejected (#" + booking.getId() + ")",
                "Your booking #" + booking.getId() + " was rejected. Reason: " + booking.getRejectionReason(),
                "BOOKING",
                booking.getId()
        );
    }

    @Transactional
    public void updateBookingStatus(Long bookingId, Booking.BookingStatus newStatus) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (newStatus == Booking.BookingStatus.ACTIVE && booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException("Only confirmed bookings can become active.");
        }
        if (newStatus == Booking.BookingStatus.COMPLETED && booking.getStatus() != Booking.BookingStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active bookings can be completed.");
        }
        if (newStatus != Booking.BookingStatus.ACTIVE && newStatus != Booking.BookingStatus.COMPLETED) {
            throw new IllegalArgumentException("Invalid booking status update.");
        }

        booking.setStatus(newStatus);
        Vehicle vehicle = booking.getVehicle();
        if (newStatus == Booking.BookingStatus.ACTIVE) {
            vehicle.setStatus(Vehicle.VehicleStatus.RENTED);
        }
        if (newStatus == Booking.BookingStatus.COMPLETED) {
            vehicle.setStatus(Vehicle.VehicleStatus.AVAILABLE);
        }
        vehicleRepository.save(vehicle);
        bookingRepository.save(booking);
    }
}
