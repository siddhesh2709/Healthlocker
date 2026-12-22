package com.healthlocker.api;

import com.healthlocker.user.UserAccount;
import com.healthlocker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {
    private final UserRepository users;

    public AccountController(UserRepository users) {
        this.users = users;
    }

    public record AccountResponse(UUID id, String email, String fullName, String role, Instant createdAt) {}
    public record UpdateProfileRequest(@NotBlank @Size(max = 255) String fullName) {}

    @GetMapping("/me")
    public AccountResponse me(Authentication authentication) {
        return toResponse(findUser(authentication));
    }

    @PutMapping("/me")
    public AccountResponse update(@RequestBody @Valid UpdateProfileRequest request, Authentication authentication) {
        UserAccount user = findUser(authentication);
        user.setFullName(request.fullName().trim());
        return toResponse(users.save(user));
    }

    private UserAccount findUser(Authentication authentication) {
        return users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
    }

    private AccountResponse toResponse(UserAccount user) {
        return new AccountResponse(user.getId(), user.getEmail(), user.getFullName(),
                user.getRole().name(), user.getCreatedAt());
    }
}
