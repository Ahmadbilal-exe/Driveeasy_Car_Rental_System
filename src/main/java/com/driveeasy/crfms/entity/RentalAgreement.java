package com.driveeasy.crfms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rental_agreements")
public class RentalAgreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false, unique = true, length = 50)
    private String agreementNumber;

    private LocalDateTime generatedAt = LocalDateTime.now();

    @Column(length = 2000)
    private String termsSummary;

    private boolean customerSigned;

    private int startingOdometer;

    private int startingFuelPercent;

    public RentalAgreement() {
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

    public String getAgreementNumber() {
        return agreementNumber;
    }

    public void setAgreementNumber(String agreementNumber) {
        this.agreementNumber = agreementNumber;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getTermsSummary() {
        return termsSummary;
    }

    public void setTermsSummary(String termsSummary) {
        this.termsSummary = termsSummary;
    }

    public boolean isCustomerSigned() {
        return customerSigned;
    }

    public void setCustomerSigned(boolean customerSigned) {
        this.customerSigned = customerSigned;
    }

    public int getStartingOdometer() {
        return startingOdometer;
    }

    public void setStartingOdometer(int startingOdometer) {
        this.startingOdometer = startingOdometer;
    }

    public int getStartingFuelPercent() {
        return startingFuelPercent;
    }

    public void setStartingFuelPercent(int startingFuelPercent) {
        this.startingFuelPercent = startingFuelPercent;
    }
}
