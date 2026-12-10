package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.*;
import com.driveeasy.crfms.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RatingComplaintService {

    private final RatingRepository ratingRepository;
    private final ComplaintRepository complaintRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public RatingComplaintService(
            RatingRepository ratingRepository,
            ComplaintRepository complaintRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.ratingRepository = ratingRepository;
        this.complaintRepository = complaintRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public void submitRating(Long bookingId, String customerEmail, int score, String feedback) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Rating score must be between 1 and 5.");
        }
        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("You can only rate your own bookings.");
        }
        if (booking.getStatus() != Booking.BookingStatus.COMPLETED) {
            throw new IllegalArgumentException("Only completed rentals can be rated.");
        }
        if (ratingRepository.existsByBookingId(bookingId)) {
            throw new IllegalArgumentException("You have already rated this booking.");
        }

        Rating rating = new Rating();
        rating.setBooking(booking);
        rating.setCustomer(customer);
        rating.setVehicle(booking.getVehicle());
        rating.setScore(score);
        rating.setFeedback(feedback != null ? feedback.trim() : "");
        ratingRepository.save(rating);
    }

    @Transactional
    public void submitComplaint(String customerEmail, Long bookingId, String subject, String description) {
        if (subject == null || subject.isBlank() || description == null || description.isBlank()) {
            throw new IllegalArgumentException("Subject and description are required.");
        }
        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));

        Booking booking = null;
        if (bookingId != null) {
            booking = bookingRepository.findById(bookingId)
                    .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
            if (!booking.getCustomer().getId().equals(customer.getId())) {
                throw new IllegalArgumentException("You can only link your own bookings.");
            }
        }

        Complaint complaint = new Complaint();
        complaint.setCustomer(customer);
        complaint.setBooking(booking);
        complaint.setSubject(subject.trim());
        complaint.setDescription(description.trim());
        complaint.setStatus(Complaint.ComplaintStatus.OPEN);
        complaintRepository.save(complaint);

        notificationService.notifyRole(
                User.Role.BRANCH_STAFF,
                "New Customer Complaint",
                customer.getFullName() + " submitted a complaint: " + complaint.getSubject(),
                "COMPLAINT",
                bookingId
        );
    }

    @Transactional
    public void respondToComplaint(
            Long complaintId,
            Complaint.ComplaintStatus status,
            String staffResponse,
            String responderEmail) {

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
        User responder = userRepository.findByEmail(responderEmail)
                .orElseThrow(() -> new IllegalArgumentException("Staff user not found."));

        complaint.setStatus(status);
        complaint.setStaffResponse(staffResponse != null ? staffResponse.trim() : "");
        complaint.setRespondedBy(responder);
        complaint.setUpdatedAt(LocalDateTime.now());
        complaintRepository.save(complaint);

        notificationService.notifyUser(
                complaint.getCustomer(),
                "Complaint Updated (" + status.name() + ")",
                "Your complaint '" + complaint.getSubject() + "' is now " + status.name() + ".",
                "COMPLAINT",
                complaint.getBooking() != null ? complaint.getBooking().getId() : null
        );
    }

    public List<Complaint> getCustomerComplaints(String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        return complaintRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
    }

    public List<Complaint> getAllComplaints() {
        return complaintRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Rating> getAllRatings() {
        return ratingRepository.findAllByOrderByCreatedAtDesc();
    }
}
