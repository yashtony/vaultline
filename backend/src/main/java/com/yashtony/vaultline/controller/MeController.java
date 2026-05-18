package com.yashtony.vaultline.controller;

import com.yashtony.vaultline.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class MeController {

    @GetMapping
    public Map<String, Object> me(@AuthenticationPrincipal User caller) {
        return Map.of(
                "id",       caller.getId(),
                "email",    caller.getEmail(),
                "fullName", caller.getFullName(),
                "role",     caller.getRole().name()
        );
    }
}
