package com.healthlocker.api;

import com.healthlocker.patient.PatientProfile;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.security.JwtService;
import com.healthlocker.user.Role;
import com.healthlocker.user.UserAccount;
import com.healthlocker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final UserRepository users;
    private final PatientRepository patients;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository users, PatientRepository patients, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users=users;
        this.patients=patients;
        this.passwordEncoder=passwordEncoder;
        this.jwtService=jwtService;
    }

    public record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min=8) String password,
                                  @NotBlank String fullName) {}
    public record LoginRequest(@Email @NotBlank String email, @Size(min=8) String password) {}
    public record AuthResponse(String accessToken, String role, String fullName, String email) {}

    @PostMapping("/register")
    @Transactional
    public AuthResponse register(@RequestBody @Valid RegisterRequest request) {
        if (users.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"An account already exists for this email");
        }
        UserAccount user=new UserAccount();
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRole(Role.PATIENT);
        users.save(user);
        if (user.getRole()==Role.PATIENT) {
            PatientProfile patient=new PatientProfile();
            patient.setUser(user);
            patient.setHealthLockerId("HL-"+java.util.UUID.randomUUID().toString().substring(0,12).toUpperCase());
            patients.save(patient);
        }
        return new AuthResponse(jwtService.generate(user),user.getRole().name(),user.getFullName(),user.getEmail());
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid LoginRequest request) {
        UserAccount user=users.findByEmailIgnoreCase(request.email().trim())
                .filter(candidate -> passwordEncoder.matches(request.password(),candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"));
        if (user.isSuspended()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Account suspended");
        return new AuthResponse(jwtService.generate(user),user.getRole().name(),user.getFullName(),user.getEmail());
    }
}
