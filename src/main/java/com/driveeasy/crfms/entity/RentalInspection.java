package com.driveeasy.crfms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rental_inspections")
public class RentalInspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InspectionType inspectionType;

    @Column(nullable = false)
    private LocalDateTime inspectionDateTime;

    @Column(nullable = false)
    private int odometer;

    @Column(nullable = false)
    private int fuelLevelPercent; // 0, 25, 50, 75, 100

    @Column(length = 1000)
    private String damageNotes;

    private String photoPath;

    private boolean customerAcknowledged;

    @Column(length = 250)
    private String inspectionResult;

    @ManyToOne
    @JoinColumn(name = "recorded_by_id")
    private User recordedBy;

    private LocalDateTime createdAt = LocalDateTime.now();

    public enum InspectionType {
        PICKUP,
        RETURN
    }

    public RentalInspection() {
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

    public InspectionType getInspectionType() {
        return inspectionType;
    }

    public void setInspectionType(InspectionType inspectionType) {
        this.inspectionType = inspectionType;
    }

    public LocalDateTime getInspectionDateTime() {
        return inspectionDateTime;
    }

    public void setInspectionDateTime(LocalDateTime inspectionDateTime) {
        this.inspectionDateTime = inspectionDateTime;
    }

    public int getOdometer() {
        return odometer;
    }

    public void setOdometer(int odometer) {
        this.odometer = odometer;
    }

    public int getFuelLevelPercent() {
        return fuelLevelPercent;
    }

    public void setFuelLevelPercent(int fuelLevelPercent) {
        this.fuelLevelPercent = fuelLevelPercent;
    }

    public String getDamageNotes() {
        return damageNotes;
    }

    public void setDamageNotes(String damageNotes) {
        this.damageNotes = damageNotes;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public boolean isCustomerAcknowledged() {
        return customerAcknowledged;
    }

    public void setCustomerAcknowledged(boolean customerAcknowledged) {
        this.customerAcknowledged = customerAcknowledged;
    }

    public String getInspectionResult() {
        return inspectionResult;
    }

    public void setInspectionResult(String inspectionResult) {
        this.inspectionResult = inspectionResult;
    }

    public User getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(User recordedBy) {
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
