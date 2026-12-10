package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.Branch;
import com.driveeasy.crfms.repository.BranchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public List<Branch> getAllBranches() {
        return branchRepository.findAll();
    }

    public List<Branch> getActiveBranches() {
        return branchRepository.findByActiveTrue();
    }

    public Branch getBranchById(Long id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Branch not found."));
    }

    @Transactional
    public void addBranch(Branch branch) {
        if (branch.getBranchName() == null || branch.getBranchName().isBlank()
                || branch.getCity() == null || branch.getCity().isBlank()) {
            throw new IllegalArgumentException("Branch name and city are required.");
        }
        if (branchRepository.existsByBranchNameAndCity(
                branch.getBranchName().trim(), branch.getCity().trim())) {
            throw new IllegalArgumentException("This branch already exists in this city.");
        }
        branch.setBranchName(branch.getBranchName().trim());
        branch.setCity(branch.getCity().trim());
        branchRepository.save(branch);
    }

    @Transactional
    public void updateBranch(Long id, String branchName, String city, String address, String phone, boolean active) {
        Branch branch = getBranchById(id);
        if (branchName == null || branchName.isBlank() || city == null || city.isBlank()) {
            throw new IllegalArgumentException("Branch name and city are required.");
        }
        branch.setBranchName(branchName.trim());
        branch.setCity(city.trim());
        branch.setAddress(address != null ? address.trim() : null);
        branch.setPhone(phone != null ? phone.trim() : null);
        branch.setActive(active);
        branchRepository.save(branch);
    }

    @Transactional
    public void deleteBranch(Long id) {
        Branch branch = getBranchById(id);
        branch.setActive(false);
        branchRepository.save(branch);
    }

    @Transactional
    public void toggleBranchStatus(Long id) {
        Branch branch = getBranchById(id);
        branch.setActive(!branch.isActive());
        branchRepository.save(branch);
    }
}
