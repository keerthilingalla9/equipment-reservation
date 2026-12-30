package com.example.equipment.security;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(Authentication authentication) {

        String role = authentication.getAuthorities().stream().map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5)).findFirst()
                .orElse("UNKNOWN");

        return new CurrentUserResponse(authentication.getName(), role);
    }

    public record CurrentUserResponse(String username, String role) {
    }
}
