package com.hospital.booking.service;

import com.hospital.booking.domain.Role;
import com.hospital.booking.dto.AuthResponse;
import com.hospital.booking.dto.LoginRequest;
import com.hospital.booking.dto.RegisterPatientRequest;
import com.hospital.booking.dto.UserView;
import com.hospital.booking.entity.Patient;
import com.hospital.booking.entity.User;
import com.hospital.booking.exception.ApiException;
import com.hospital.booking.repository.PatientRepository;
import com.hospital.booking.repository.UserRepository;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PatientRepository patientRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserView registerPatient(RegisterPatientRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.PATIENT);
        user = userRepository.save(user);
        patientRepository.save(new Patient(user, request.dateOfBirth(), request.phoneNumber()));
        return toUserView(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return new AuthResponse(jwtService.generateToken(principal), "Bearer",
                jwtService.getExpirationSeconds(), toUserView(user));
    }

    private UserView toUserView(User user) {
        return new UserView(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), user.getRole());
    }
}
