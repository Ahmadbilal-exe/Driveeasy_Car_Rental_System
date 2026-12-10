package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.CustomerVerification;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.CustomerVerificationRepository;
import com.driveeasy.crfms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerVerificationService {

    private final CustomerVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public CustomerVerificationService(
            CustomerVerificationRepository verificationRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            NotificationService notificationService) {
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    public Optional<CustomerVerification> getByUserEmail(String email) {
        return userRepository.findByEmail(email)
                .flatMap(u -> verificationRepository.findByUserId(u.getId()));
    }

    public List<CustomerVerification> getAllVerifications() {
        return verificationRepository.findAllByOrderBySubmittedAtDesc();
    }

    public List<CustomerVerification> getPendingVerifications() {
        return verificationRepository.findByStatusOrderBySubmittedAtDesc(
                CustomerVerification.VerificationStatus.PENDING);
    }

    @Transactional
    public CustomerVerification submitVerification(
            String email,
            LocalDate dateOfBirth,
            String cnicNumber,
            String drivingLicenseNumber,
            LocalDate licenseExpiryDate,
            MultipartFile cnicFile,
            MultipartFile licenseFile) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (dateOfBirth == null || !dateOfBirth.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth must be in the past.");
        }
        if (cnicNumber == null || cnicNumber.trim().length() < 5) {
            throw new IllegalArgumentException("Valid CNIC number is required.");
        }
        if (drivingLicenseNumber == null || drivingLicenseNumber.trim().length() < 4) {
            throw new IllegalArgumentException("Valid driving license number is required.");
        }
        if (licenseExpiryDate == null) {
            throw new IllegalArgumentException("License expiry date is required.");
        }

        CustomerVerification cv = verificationRepository.findByUserId(user.getId())
                .orElse(new CustomerVerification());

        cv.setUser(user);
        cv.setDateOfBirth(dateOfBirth);
        cv.setCnicNumber(cnicNumber.trim());
        cv.setDrivingLicenseNumber(drivingLicenseNumber.trim());
        cv.setLicenseExpiryDate(licenseExpiryDate);
        cv.setStatus(CustomerVerification.VerificationStatus.PENDING);
        cv.setRejectionReason(null);
        cv.setSubmittedAt(LocalDateTime.now());
        cv.setReviewedAt(null);
        cv.setReviewedBy(null);

        if (cnicFile != null && !cnicFile.isEmpty()) {
            cv.setCnicDocumentPath(fileStorageService.storeFile(cnicFile, "verifications"));
        } else if (cv.getCnicDocumentPath() == null) {
            throw new IllegalArgumentException("CNIC document file is required.");
        }

        if (licenseFile != null && !licenseFile.isEmpty()) {
            cv.setLicenseDocumentPath(fileStorageService.storeFile(licenseFile, "verifications"));
        } else if (cv.getLicenseDocumentPath() == null) {
            throw new IllegalArgumentException("Driving license document file is required.");
        }

        CustomerVerification saved = verificationRepository.save(cv);

        notificationService.notifyRole(
                User.Role.BRANCH_STAFF,
                "New Verification Submitted",
                "Customer " + user.getFullName() + " submitted verification documents for review.",
                "VERIFICATION",
                null
        );

        return saved;
    }

    @Transactional
    public void reviewVerification(
            Long verificationId,
            CustomerVerification.VerificationStatus decision,
            String rejectionReason,
            String reviewerEmail) {

        if (decision != CustomerVerification.VerificationStatus.APPROVED
                && decision != CustomerVerification.VerificationStatus.REJECTED) {
            throw new IllegalArgumentException("Invalid verification decision.");
        }

        CustomerVerification cv = verificationRepository.findById(verificationId)
                .orElseThrow(() -> new IllegalArgumentException("Verification record not found."));

        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new IllegalArgumentException("Reviewer not found."));

        if (decision == CustomerVerification.VerificationStatus.REJECTED
                && (rejectionReason == null || rejectionReason.isBlank())) {
            throw new IllegalArgumentException("Rejection reason is required when rejecting documents.");
        }

        cv.setStatus(decision);
        cv.setRejectionReason(decision == CustomerVerification.VerificationStatus.REJECTED ? rejectionReason.trim() : null);
        cv.setReviewedAt(LocalDateTime.now());
        cv.setReviewedBy(reviewer);
        verificationRepository.save(cv);

        notificationService.notifyUser(
                cv.getUser(),
                "Verification " + decision.name(),
                decision == CustomerVerification.VerificationStatus.APPROVED
                        ? "Your identity and driving license documents have been approved."
                        : "Your verification was rejected: " + cv.getRejectionReason(),
                "VERIFICATION",
                null
        );
    }

    /**
     * Checks if customer is eligible for self-drive on the given rental dates.
     * Returns null if eligible, or an explanatory reason if not eligible.
     */
    public String getSelfDriveIneligibilityReason(User customer, LocalDate pickupDate, LocalDate returnDate) {
        Optional<CustomerVerification> opt = verificationRepository.findByUserId(customer.getId());
        if (opt.isEmpty()) {
            return "Self-drive requires approved CNIC & Driving License verification. Please submit your documents or select With Driver.";
        }
        CustomerVerification cv = opt.get();
        if (cv.getStatus() != CustomerVerification.VerificationStatus.APPROVED) {
            return "Your verification status is " + cv.getStatus() + ". Self-drive requires APPROVED verification; you may select With Driver.";
        }
        LocalDate referenceDate = pickupDate != null ? pickupDate : LocalDate.now();
        int age = Period.between(cv.getDateOfBirth(), referenceDate).getYears();
        if (age < 21) {
            return "Self-drive is restricted to drivers aged 21 or older. Please select the With Driver option.";
        }
        LocalDate endCheck = returnDate != null ? returnDate : LocalDate.now();
        if (!cv.getLicenseExpiryDate().isAfter(endCheck)) {
            return "Your driving license is expired or expires before the return date. Please select With Driver or update your license.";
        }
        return null;
    }

    public CustomerVerification getById(Long id) {
        return verificationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Verification record not found."));
    }
}
