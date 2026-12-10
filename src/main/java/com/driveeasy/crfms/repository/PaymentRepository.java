package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBookingIdOrderByPaidAtDesc(Long bookingId);

    boolean existsByBookingIdAndPaymentType(Long bookingId, Payment.PaymentType paymentType);
}
