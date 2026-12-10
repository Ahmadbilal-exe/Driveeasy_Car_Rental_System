package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByBookingId(Long bookingId);

    List<Invoice> findByBookingCustomerIdOrderByGeneratedAtDesc(Long customerId);

    List<Invoice> findAllByOrderByGeneratedAtDesc();

    @Query("SELECT COALESCE(SUM(i.totalCharges), 0) FROM Invoice i")
    double sumTotalRevenue();
}
