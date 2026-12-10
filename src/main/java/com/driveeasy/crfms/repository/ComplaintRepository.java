package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    List<Complaint> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Complaint> findAllByOrderByCreatedAtDesc();

    long countByStatus(Complaint.ComplaintStatus status);
}
