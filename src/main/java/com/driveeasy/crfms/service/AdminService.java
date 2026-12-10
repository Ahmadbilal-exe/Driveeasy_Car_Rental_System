package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public void createStaffAccount(
            String fullName,
            String email,
            String phone,
            String password,
            User.Role role) {

        if (role == User.Role.CUSTOMER) {
            throw new IllegalArgumentException(
                    "Customers must register via public registration.");
        }
        if (fullName == null || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPhone(phone != null ? phone.trim() : "");
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setActive(true);

        userRepository.save(user);
    }

    @Transactional
    public void toggleAccountStatus(Long userId, String currentAdminEmail) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (target.getEmail().equalsIgnoreCase(currentAdminEmail)) {
            throw new IllegalArgumentException("You cannot deactivate your own Admin account.");
        }

        target.setActive(!target.isActive());
        userRepository.save(target);
    }
}
