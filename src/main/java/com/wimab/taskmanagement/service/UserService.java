
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.dto.RegisterRequest;
import com.wimab.taskmanagement.dto.RegisterResponse;
import com.wimab.taskmanagement.dto.UserResponse;
import com.wimab.taskmanagement.dto.UserProfileResponse;
import com.wimab.taskmanagement.dto.UpdateProfileRequest;
import com.wimab.taskmanagement.dto.ChangePasswordRequest;
import com.wimab.taskmanagement.dto.DeleteAccountRequest;

import com.wimab.taskmanagement.entity.User;

import com.wimab.taskmanagement.exception.EmailAlreadyRegisteredException;
import com.wimab.taskmanagement.exception.ResourceNotFoundException;
import com.wimab.taskmanagement.exception.InvalidUserStateException;

import com.wimab.taskmanagement.repository.UserRepository;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // USER REGISTRATION

    public RegisterResponse registerUser(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered");
        }

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");
        user.setActive(true);
        user.setDeleted(false);

        User savedUser = userRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole(),
                "Account registered successfully!"
        );
    }

    public User getUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));
    }

    // ADMIN USER MANAGEMENT

    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .filter(user -> !user.isDeleted())
                .map(this::mapToUserResponse)
                .toList();
    }

    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User with ID " + id + " was not found"));

        if (user.isDeleted()) {
            throw new ResourceNotFoundException(
                    "User with ID " + id + " was not found");
        }

        return mapToUserResponse(user);
    }

    // USER PROFILE MANAGEMENT

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(String email) {

        User user = getUserByEmail(email);

        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }

    @Transactional
    public UserProfileResponse updateMyProfile(
            String email,
            UpdateProfileRequest request) {

        User user = getUserByEmail(email);

        user.setFullName(request.getFullName().trim());

        User savedUser = userRepository.save(user);

        return new UserProfileResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    // PASSWORD MANAGEMENT

    @Transactional
    public void changeMyPassword(
            String email,
            ChangePasswordRequest request) {

        User user = getUserByEmail(email);

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        if (!request.getNewPassword().equals(
                request.getConfirmNewPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password and confirmation do not match"
            );
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from the current password"
            );
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        userRepository.save(user);
    }

    // USER ACCOUNT DELETION - SOFT DELETE

    @Transactional
    public void deleteMyAccount(
            String email,
            DeleteAccountRequest request) {

        User user = getUserByEmail(email);

        if (user.isDeleted()) {
            throw new InvalidUserStateException(
                    "This account has already been deleted");
        }

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        // Prevent deletion of the last active administrator.
        if ("ADMIN".equals(user.getRole())) {

            long activeAdmins =
                    userRepository.countByRoleAndActiveTrueAndDeletedFalse(
                            "ADMIN");

            if (activeAdmins <= 1) {
                throw new InvalidUserStateException(
                        "The last active administrator cannot delete their account");
            }
        }

        // Perform soft deletion.
        user.setActive(false);
        user.setDeleted(true);
        user.setDeletedAt(LocalDateTime.now());

        userRepository.saveAndFlush(user);
    }

    // ADMIN ACCOUNT DEACTIVATION

    @Transactional
    public UserResponse deactivateUser(
            Long id,
            String administratorEmail) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User with ID " + id + " was not found"));

        if (user.isDeleted()) {
            throw new InvalidUserStateException(
                    "A deleted account cannot be deactivated again");
        }

        if (!user.isActive()) {
            throw new InvalidUserStateException(
                    "This account is already inactive");
        }

        if (user.getEmail().equalsIgnoreCase(administratorEmail)) {
            throw new InvalidUserStateException(
                    "You cannot deactivate your own administrator account");
        }

        if ("ADMIN".equals(user.getRole())) {

            long activeAdmins =
                    userRepository.countByRoleAndActiveTrueAndDeletedFalse(
                            "ADMIN");

            if (activeAdmins <= 1) {
                throw new InvalidUserStateException(
                        "The last active administrator cannot be deactivated");
            }
        }

        user.setActive(false);

        User savedUser = userRepository.saveAndFlush(user);

        return mapToUserResponse(savedUser);
    }

    // ADMIN ACCOUNT ACTIVATION

    @Transactional
    public UserResponse activateUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User with ID " + id + " was not found"));

        if (user.isDeleted()) {
            throw new InvalidUserStateException(
                    "A deleted account cannot be reactivated");
        }

        if (user.isActive()) {
            throw new InvalidUserStateException(
                    "This account is already active");
        }

        user.setActive(true);

        User savedUser = userRepository.saveAndFlush(user);

        return mapToUserResponse(savedUser);
    }

    // MAP USER ENTITY TO RESPONSE

    private UserResponse mapToUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isActive()
        );
    }

    // ADMIN USER SEARCH AND FILTERING

    @Transactional(readOnly = true)
    public List<UserResponse> searchUsers(
            String name,
            String email,
            String role,
            Boolean active) {

        if (role != null && !role.isBlank()) {

            role = role.trim().toUpperCase();

            if (!role.equals("USER") && !role.equals("ADMIN")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Role must be USER or ADMIN"
                );
            }
        }

        final String searchName =
                name == null || name.isBlank()
                        ? null
                        : name.trim().toLowerCase();

        final String searchEmail =
                email == null || email.isBlank()
                        ? null
                        : email.trim().toLowerCase();

        final String searchRole = role;

        Specification<User> specification = (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Exclude soft-deleted accounts.
            predicates.add(
                    criteriaBuilder.isFalse(root.get("deleted"))
            );

            if (searchName != null) {
                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("fullName")),
                                "%" + searchName + "%"
                        )
                );
            }

            if (searchEmail != null) {
                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("email")),
                                "%" + searchEmail + "%"
                        )
                );
            }

            if (searchRole != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("role"),
                                searchRole
                        )
                );
            }

            if (active != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("active"),
                                active
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };

        return userRepository.findAll(specification)
                .stream()
                .map(this::mapToUserResponse)
                .toList();
    }
}
