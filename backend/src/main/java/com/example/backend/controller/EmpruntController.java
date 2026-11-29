package com.example.backend.controller;

import com.example.backend.dto.EmpruntRequest;
import com.example.backend.dto.EmpruntResponse;
import com.example.backend.service.EmpruntService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/emprunts")
public class EmpruntController {

    @Autowired
    private EmpruntService empruntService;

    // POST /emprunts → emprunter un livre (lecteur connecté)
    @PostMapping
    public ResponseEntity<EmpruntResponse> emprunter(
            Authentication authentication,
            @Valid @RequestBody EmpruntRequest request) {

        String email = authentication.getName();
        EmpruntResponse response = empruntService.emprunterLivre(email, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // PATCH /emprunts/{id}/retour → marquer un emprunt comme retourné (lecteur propriétaire ou admin)
    @PatchMapping("/{id}/retour")
    public ResponseEntity<EmpruntResponse> retourner(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        EmpruntResponse response = empruntService.retournerLivre(id, email, isAdmin);
        return ResponseEntity.ok(response);
    }
}
