package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.Booking;
import com.driveeasy.crfms.entity.DriverAssignment;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.BookingRepository;
import com.driveeasy.crfms.repository.DriverAssignmentRepository;
import com.driveeasy.crfms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DriverAssignmentService {

    private final DriverAssignmentRepository assignmentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public DriverAssignmentService(
            DriverAssignmentRepository assignmentRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.assignmentRepository = assignmentRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public List<User> getActiveDrivers() {
        return userRepository.findActiveByRole(User.Role.DRIVER);
    }

    public List<DriverAssignment> getDriverTrips(String driverEmail) {
        User driver = userRepository.findByEmail(driverEmail)
                .orElseThrow(() -> new IllegalArgumentException("Driver not found."));
        return assignmentRepository.findByDriverIdOrderByAssignedAtDesc(driver.getId());
    }

    public Optional<DriverAssignment> getByBookingId(Long bookingId) {
        return assignmentRepository.findByBookingId(bookingId);
    }

    @Transactional
    public void assignDriver(Long bookingId, Long driverId, String staffEmail, String notes) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.isWithDriver()) {
            throw new IllegalArgumentException("This booking is self-drive and does not require a driver.");
        }
        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED
                && booking.getStatus() != Booking.BookingStatus.ACTIVE) {
            throw new IllegalArgumentException("Driver can only be assigned to CONFIRMED or ACTIVE bookings.");
        }

        User driver = userRepository.findById(driverId)
                .orElseThrow(() -> new IllegalArgumentException("Driver not found."));
        if (driver.getRole() != User.Role.DRIVER || !driver.isActive()) {
            throw new IllegalArgumentException("Selected user is not an active driver.");
        }

        if (assignmentRepository.hasOverlappingDriverTrip(
                driverId, bookingId, booking.getPickupDate(), booking.getReturnDate())) {
            throw new IllegalArgumentException("Driver is already assigned to an overlapping trip.");
        }

        User staff = userRepository.findByEmail(staffEmail).orElse(null);

        DriverAssignment assignment = assignmentRepository.findByBookingId(bookingId)
                .orElse(new DriverAssignment());
        assignment.setBooking(booking);
        assignment.setDriver(driver);
        assignment.setAssignedBy(staff);
        assignment.setAssignedAt(LocalDateTime.now());
        assignment.setUpdatedAt(LocalDateTime.now());
        assignment.setStatus(DriverAssignment.TripStatus.ASSIGNED);
        assignment.setNotes(notes);
        assignmentRepository.save(assignment);

        notificationService.notifyUser(
                driver,
                "New Trip Assigned (Booking #" + booking.getId() + ")",
                "You have been assigned to " + booking.getVehicle().getBrand() + " "
                        + booking.getVehicle().getModel() + " from " + booking.getPickupDate()
                        + " to " + booking.getReturnDate() + ".",
                "TRIP",
                booking.getId()
        );
        notificationService.notifyUser(
                booking.getCustomer(),
                "Driver Assigned (Booking #" + booking.getId() + ")",
                "Driver " + driver.getFullName() + " (" + driver.getPhone() + ") has been assigned to your trip.",
                "TRIP",
                booking.getId()
        );
    }

    @Transactional
    public void updateTripStatus(Long assignmentId, DriverAssignment.TripStatus newStatus, String driverEmail) {
        DriverAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Trip assignment not found."));

        User driver = userRepository.findByEmail(driverEmail)
                .orElseThrow(() -> new IllegalArgumentException("Driver not found."));

        if (!assignment.getDriver().getId().equals(driver.getId()) && driver.getRole() != User.Role.ADMIN) {
            throw new IllegalArgumentException("You are not authorized to update this trip.");
        }

        assignment.setStatus(newStatus);
        assignment.setUpdatedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        notificationService.notifyRole(
                User.Role.BRANCH_STAFF,
                "Trip Status Updated (Booking #" + assignment.getBooking().getId() + ")",
                "Driver " + driver.getFullName() + " updated trip status to " + newStatus.name() + ".",
                "TRIP",
                assignment.getBooking().getId()
        );
    }
}
