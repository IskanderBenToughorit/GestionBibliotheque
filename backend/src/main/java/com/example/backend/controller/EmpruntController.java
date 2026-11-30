package com.example.backend.controller;

import com.example.backend.dto.EmpruntRequest;
import com.example.backend.dto.EmpruntResponse;
import com.example.backend.service.EmpruntService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/emprunts")
public class EmpruntController {

    @Autowired
    private EmpruntService empruntService;

    // GET /emprunts                      → tous les emprunts (ADMIN)
    // GET /emprunts?statut=RETOURNE      → filtrer par statut
    // GET /emprunts?retard=true          → uniquement les retards
    @GetMapping
    public ResponseEntity<List<EmpruntResponse>> getTousLesEmprunts(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) Boolean retard) {
        return ResponseEntity.ok(empruntService.getTousLesEmprunts(statut, retard));
    }

    // GET /emprunts/mes-emprunts                   → mon historique (LECTEUR)
    // GET /emprunts/mes-emprunts?statut=RETOURNE   → filtrer par statut
    @GetMapping("/mes-emprunts")
    public ResponseEntity<List<EmpruntResponse>> getMesEmprunts(
            Authentication authentication,
            @RequestParam(required = false) String statut) {
        return ResponseEntity.ok(empruntService.getMesEmprunts(authentication.getName(), statut));
    }
    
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