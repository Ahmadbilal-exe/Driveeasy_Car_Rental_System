package com.driveeasy.crfms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false, unique = true, length = 50)
    private String invoiceNumber;

    private LocalDateTime generatedAt = LocalDateTime.now();

    private double baseRentalCharge;
    private double driverCharge;
    private double branchReturnFee;

    private long lateReturnHours;
    private double lateReturnFine;

    private double fuelShortageCharge;
    private int extraMileageKm;
    private double extraMileageCharge;
    private double damageCharge;

    private double totalCharges;
    private double securityDepositHeld;
    private double depositDeduction;
    private double refundAmount;
    private double netPayable;

    @Enumerated(EnumType.STRING)
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    public enum InvoiceStatus {
        ISSUED,
        SETTLED
    }

    public Invoice() {
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public double getBaseRentalCharge() {
        return baseRentalCharge;
    }

    public void setBaseRentalCharge(double baseRentalCharge) {
        this.baseRentalCharge = baseRentalCharge;
    }

    public double getDriverCharge() {
        return driverCharge;
    }

    public void setDriverCharge(double driverCharge) {
        this.driverCharge = driverCharge;
    }

    public double getBranchReturnFee() {
        return branchReturnFee;
    }

    public void setBranchReturnFee(double branchReturnFee) {
        this.branchReturnFee = branchReturnFee;
    }

    public long getLateReturnHours() {
        return lateReturnHours;
    }

    public void setLateReturnHours(long lateReturnHours) {
        this.lateReturnHours = lateReturnHours;
    }

    public double getLateReturnFine() {
        return lateReturnFine;
    }

    public void setLateReturnFine(double lateReturnFine) {
        this.lateReturnFine = lateReturnFine;
    }

    public double getFuelShortageCharge() {
        return fuelShortageCharge;
    }

    public void setFuelShortageCharge(double fuelShortageCharge) {
        this.fuelShortageCharge = fuelShortageCharge;
    }

    public int getExtraMileageKm() {
        return extraMileageKm;
    }

    public void setExtraMileageKm(int extraMileageKm) {
        this.extraMileageKm = extraMileageKm;
    }

    public double getExtraMileageCharge() {
        return extraMileageCharge;
    }

    public void setExtraMileageCharge(double extraMileageCharge) {
        this.extraMileageCharge = extraMileageCharge;
    }

    public double getDamageCharge() {
        return damageCharge;
    }

    public void setDamageCharge(double damageCharge) {
        this.damageCharge = damageCharge;
    }

    public double getTotalCharges() {
        return totalCharges;
    }

    public void setTotalCharges(double totalCharges) {
        this.totalCharges = totalCharges;
    }

    public double getSecurityDepositHeld() {
        return securityDepositHeld;
    }

    public void setSecurityDepositHeld(double securityDepositHeld) {
        this.securityDepositHeld = securityDepositHeld;
    }

    public double getDepositDeduction() {
        return depositDeduction;
    }

    public void setDepositDeduction(double depositDeduction) {
        this.depositDeduction = depositDeduction;
    }

    public double getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(double refundAmount) {
        this.refundAmount = refundAmount;
    }

    public double getNetPayable() {
        return netPayable;
    }

    public void setNetPayable(double netPayable) {
        this.netPayable = netPayable;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }
}
