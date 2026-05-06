package com.campusiq.service;

import com.campusiq.dto.RegisterRequest;
import com.campusiq.entity.Role;
import com.campusiq.entity.User;
import com.campusiq.repository.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerUser(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("An account already exists with this email.");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setDepartment(request.getDepartment().trim());
        user.setRole(request.getRole() == null ? Role.STUDENT : request.getRole());
        return userRepository.save(user);
    }

    @Transactional
    public User registerStudent(RegisterRequest request) {
        request.setRole(Role.STUDENT);
        return registerUser(request);
    }

    @Transactional
    public User createAdminIfMissing(String name, String email, String rawPassword, String department) {
        String normalizedEmail = normalizeEmail(email);
        Optional<User> existing = userRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            return existing.get();
        }

        User admin = new User();
        admin.setName(name);
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(rawPassword));
        admin.setDepartment(department);
        admin.setRole(Role.ADMIN);
        return userRepository.save(admin);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(normalizeEmail(email));
    }

    @Transactional(readOnly = true)
    public long countUsers() {
        return userRepository.count();
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
