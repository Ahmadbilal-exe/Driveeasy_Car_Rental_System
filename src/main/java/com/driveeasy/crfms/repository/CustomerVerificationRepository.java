package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.CustomerVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerVerificationRepository extends JpaRepository<CustomerVerification, Long> {

    Optional<CustomerVerification> findByUserId(Long userId);

    List<CustomerVerification> findByStatusOrderBySubmittedAtDesc(CustomerVerification.VerificationStatus status);

    List<CustomerVerification> findAllByOrderBySubmittedAtDesc();

    long countByStatus(CustomerVerification.VerificationStatus status);
}
