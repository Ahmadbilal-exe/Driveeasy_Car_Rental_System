package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.*;
import com.driveeasy.crfms.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class RentalLifecycleService {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final RentalInspectionRepository inspectionRepository;
    private final RentalAgreementRepository agreementRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    @Value("${app.pricing.late-fee-per-hour:500}")
    private double lateFeePerHour;

    @Value("${app.pricing.fuel-shortage-fee-per-quarter:1500}")
    private double fuelFeePerQuarter;

    @Value("${app.pricing.extra-mileage-fee-per-km:50}")
    private double extraMileageFeePerKm;

    @Value("${app.pricing.free-km-per-day:250}")
    private int freeKmPerDay;

    @Value("${app.pricing.security-deposit:10000}")
    private double defaultSecurityDeposit;

    public RentalLifecycleService(
            BookingRepository bookingRepository,
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            RentalInspectionRepository inspectionRepository,
            RentalAgreementRepository agreementRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            FileStorageService fileStorageService,
            NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.inspectionRepository = inspectionRepository;
        this.agreementRepository = agreementRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    @Transactional
    public RentalAgreement processPickup(
            Long bookingId,
            LocalDateTime pickupDateTime,
            int startingOdometer,
            int fuelLevelPercent,
            String damageNotes,
            boolean customerAcknowledged,
            MultipartFile photoFile,
            String staffEmail) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException("Only CONFIRMED bookings can be picked up.");
        }
        if (!customerAcknowledged) {
            throw new IllegalArgumentException("Customer acknowledgement is required for pickup.");
        }

        Vehicle vehicle = booking.getVehicle();
        if (startingOdometer < vehicle.getMileage()) {
            throw new IllegalArgumentException(
                    "Starting odometer (" + startingOdometer + " km) cannot be less than current vehicle mileage ("
                            + vehicle.getMileage() + " km).");
        }
        if (fuelLevelPercent < 0 || fuelLevelPercent > 100) {
            throw new IllegalArgumentException("Fuel level must be between 0% and 100%.");
        }

        User staff = userRepository.findByEmail(staffEmail).orElse(null);

        RentalInspection pickup = new RentalInspection();
        pickup.setBooking(booking);
        pickup.setInspectionType(RentalInspection.InspectionType.PICKUP);
        pickup.setInspectionDateTime(pickupDateTime != null ? pickupDateTime : LocalDateTime.now());
        pickup.setOdometer(startingOdometer);
        pickup.setFuelLevelPercent(fuelLevelPercent);
        pickup.setDamageNotes(damageNotes);
        pickup.setCustomerAcknowledged(true);
        pickup.setInspectionResult("PASSED_PICKUP");
        pickup.setRecordedBy(staff);
        if (photoFile != null && !photoFile.isEmpty()) {
            pickup.setPhotoPath(fileStorageService.storeFile(photoFile, "inspections"));
        }
        inspectionRepository.save(pickup);

        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId)
                .orElse(new RentalAgreement());
        agreement.setBooking(booking);
        agreement.setAgreementNumber("AGR-" + booking.getId() + "-" + System.currentTimeMillis() % 10000);
        agreement.setGeneratedAt(LocalDateTime.now());
        agreement.setCustomerSigned(true);
        agreement.setStartingOdometer(startingOdometer);
        agreement.setStartingFuelPercent(fuelLevelPercent);
        agreement.setTermsSummary(
                "DriveEasy CRFMS Standard Rental Agreement. Customer agrees to return vehicle "
                        + vehicle.getBrand() + " " + vehicle.getModel() + " (" + vehicle.getRegistrationNumber() + ") "
                        + "with at least " + fuelLevelPercent + "% fuel and within " + freeKmPerDay + " km/day allowance. "
                        + "Late return fine: PKR " + String.format("%.0f", lateFeePerHour) + "/hr. "
                        + "Extra mileage: PKR " + String.format("%.0f", extraMileageFeePerKm) + "/km.");
        RentalAgreement savedAgreement = agreementRepository.save(agreement);

        vehicle.setMileage(startingOdometer);
        vehicle.setStatus(Vehicle.VehicleStatus.RENTED);
        vehicleRepository.save(vehicle);

        booking.setStatus(Booking.BookingStatus.ACTIVE);
        bookingRepository.save(booking);

        notificationService.notifyUser(
                booking.getCustomer(),
                "Rental Started (#" + booking.getId() + ")",
                "Your vehicle pickup is complete. Rental agreement " + savedAgreement.getAgreementNumber() + " is ready.",
                "RENTAL",
                booking.getId()
        );

        return savedAgreement;
    }

    @Transactional
    public Invoice processReturn(
            Long bookingId,
            LocalDateTime returnDateTime,
            int endingOdometer,
            int fuelLevelPercent,
            String newDamageNotes,
            double damageCharge,
            String inspectionResult,
            MultipartFile photoFile,
            String staffEmail) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (booking.getStatus() != Booking.BookingStatus.ACTIVE) {
            throw new IllegalArgumentException("Only ACTIVE rentals can be returned.");
        }

        Optional<RentalInspection> pickupOpt = inspectionRepository.findByBookingIdAndInspectionType(
                bookingId, RentalInspection.InspectionType.PICKUP);

        int startOdometer = pickupOpt.map(RentalInspection::getOdometer)
                .orElse(booking.getVehicle().getMileage());
        int startFuel = pickupOpt.map(RentalInspection::getFuelLevelPercent).orElse(100);

        if (endingOdometer < startOdometer) {
            throw new IllegalArgumentException(
                    "Ending odometer (" + endingOdometer + " km) cannot be less than starting odometer ("
                            + startOdometer + " km).");
        }
        if (fuelLevelPercent < 0 || fuelLevelPercent > 100) {
            throw new IllegalArgumentException("Fuel level must be between 0% and 100%.");
        }
        if (damageCharge < 0) {
            throw new IllegalArgumentException("Damage charge cannot be negative.");
        }

        User staff = userRepository.findByEmail(staffEmail).orElse(null);
        LocalDateTime actualReturn = returnDateTime != null ? returnDateTime : LocalDateTime.now();

        RentalInspection ret = new RentalInspection();
        ret.setBooking(booking);
        ret.setInspectionType(RentalInspection.InspectionType.RETURN);
        ret.setInspectionDateTime(actualReturn);
        ret.setOdometer(endingOdometer);
        ret.setFuelLevelPercent(fuelLevelPercent);
        ret.setDamageNotes(newDamageNotes);
        ret.setCustomerAcknowledged(true);
        ret.setInspectionResult(inspectionResult != null && !inspectionResult.isBlank() ? inspectionResult : "COMPLETED");
        ret.setRecordedBy(staff);
        if (photoFile != null && !photoFile.isEmpty()) {
            ret.setPhotoPath(fileStorageService.storeFile(photoFile, "inspections"));
        }
        inspectionRepository.save(ret);

        // Calculate invoice without modifying original booking.totalAmount
        long days = Math.max(1, ChronoUnit.DAYS.between(booking.getPickupDate(), booking.getReturnDate()));
        double baseCharge = booking.getBaseAmount() != null ? booking.getBaseAmount() : days * booking.getVehicle().getDailyRate();
        double driverCharge = booking.getDriverFee() != null ? booking.getDriverFee() : (booking.isWithDriver() ? days * 2000.0 : 0.0);
        double branchFee = booking.getBranchFee() != null ? booking.getBranchFee() : (!booking.getPickupBranch().getId().equals(booking.getReturnBranch().getId()) ? 2000.0 : 0.0);

        LocalDateTime expectedReturn = booking.getReturnDate().atTime(18, 0);
        long lateHours = actualReturn.isAfter(expectedReturn)
                ? Math.max(1, ChronoUnit.HOURS.between(expectedReturn, actualReturn))
                : 0;
        double lateFine = lateHours * lateFeePerHour;

        double fuelShortageCharge = 0.0;
        if (fuelLevelPercent < startFuel) {
            int quartersShort = (int) Math.ceil((startFuel - fuelLevelPercent) / 25.0);
            fuelShortageCharge = quartersShort * fuelFeePerQuarter;
        }

        int distanceDriven = endingOdometer - startOdometer;
        int allowedKm = (int) (days * freeKmPerDay);
        int extraKm = Math.max(0, distanceDriven - allowedKm);
        double extraMileageCharge = extraKm * extraMileageFeePerKm;

        double totalCharges = baseCharge + driverCharge + branchFee + lateFine
                + fuelShortageCharge + extraMileageCharge + damageCharge;

        double depositHeld = booking.getDepositStatus() == Booking.DepositStatus.PAID
                ? (booking.getSecurityDeposit() != null ? booking.getSecurityDeposit() : defaultSecurityDeposit)
                : 0.0;

        double extraFees = lateFine + fuelShortageCharge + extraMileageCharge + damageCharge;
        double depositDeduction = Math.min(depositHeld, extraFees);
        double refundAmount = Math.max(0.0, depositHeld - depositDeduction);
        double netPayable = Math.max(0.0, totalCharges - depositHeld);

        Invoice invoice = invoiceRepository.findByBookingId(bookingId).orElse(new Invoice());
        invoice.setBooking(booking);
        invoice.setInvoiceNumber("INV-" + booking.getId() + "-" + System.currentTimeMillis() % 10000);
        invoice.setGeneratedAt(LocalDateTime.now());
        invoice.setBaseRentalCharge(baseCharge);
        invoice.setDriverCharge(driverCharge);
        invoice.setBranchReturnFee(branchFee);
        invoice.setLateReturnHours(lateHours);
        invoice.setLateReturnFine(lateFine);
        invoice.setFuelShortageCharge(fuelShortageCharge);
        invoice.setExtraMileageKm(extraKm);
        invoice.setExtraMileageCharge(extraMileageCharge);
        invoice.setDamageCharge(damageCharge);
        invoice.setTotalCharges(totalCharges);
        invoice.setSecurityDepositHeld(depositHeld);
        invoice.setDepositDeduction(depositDeduction);
        invoice.setRefundAmount(refundAmount);
        invoice.setNetPayable(netPayable);
        invoice.setStatus(Invoice.InvoiceStatus.ISSUED);
        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Update booking & vehicle
        booking.setStatus(Booking.BookingStatus.COMPLETED);
        if (depositHeld > 0) {
            if (refundAmount == depositHeld) {
                booking.setDepositStatus(Booking.DepositStatus.REFUNDED);
            } else if (refundAmount > 0) {
                booking.setDepositStatus(Booking.DepositStatus.PARTIALLY_REFUNDED);
            } else {
                booking.setDepositStatus(Booking.DepositStatus.FORFEITED);
            }
            if (refundAmount > 0) {
                Payment refund = new Payment();
                refund.setBooking(booking);
                refund.setAmount(refundAmount);
                refund.setPaymentType(Payment.PaymentType.REFUND);
                refund.setPaymentMethod(Payment.PaymentMethod.SIMULATED_CARD);
                refund.setStatus(Payment.PaymentStatus.REFUNDED);
                refund.setTransactionRef("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                paymentRepository.save(refund);
            }
        }
        bookingRepository.save(booking);

        Vehicle vehicle = booking.getVehicle();
        vehicle.setMileage(endingOdometer);
        vehicle.setBranch(booking.getReturnBranch());
        vehicle.setStatus(Vehicle.VehicleStatus.AVAILABLE);
        vehicleRepository.save(vehicle);

        notificationService.notifyUser(
                booking.getCustomer(),
                "Vehicle Returned & Invoice Ready (#" + savedInvoice.getInvoiceNumber() + ")",
                "Your rental #" + booking.getId() + " is completed. Total charges: PKR "
                        + String.format("%.0f", totalCharges) + ". Deposit refund: PKR "
                        + String.format("%.0f", refundAmount) + ".",
                "INVOICE",
                booking.getId()
        );

        return savedInvoice;
    }

    public Invoice getInvoiceForUser(Long invoiceId, String userEmail) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found."));
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        boolean isStaffOrAdmin = user.getRole() == User.Role.ADMIN || user.getRole() == User.Role.BRANCH_STAFF;
        boolean isOwner = invoice.getBooking().getCustomer().getId().equals(user.getId());
        if (!isStaffOrAdmin && !isOwner) {
            throw new IllegalArgumentException("Access denied to this invoice.");
        }
        return invoice;
    }

    public RentalAgreement getAgreementForUser(Long bookingId, String userEmail) {
        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Rental agreement not found."));
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        boolean isStaffOrAdmin = user.getRole() == User.Role.ADMIN || user.getRole() == User.Role.BRANCH_STAFF;
        boolean isOwner = agreement.getBooking().getCustomer().getId().equals(user.getId());
        if (!isStaffOrAdmin && !isOwner) {
            throw new IllegalArgumentException("Access denied to this rental agreement.");
        }
        return agreement;
    }

    public List<Invoice> getCustomerInvoices(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        return invoiceRepository.findByBookingCustomerIdOrderByGeneratedAtDesc(user.getId());
    }
}
