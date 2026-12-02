package com.example.backend.controller;

import com.example.backend.dto.ProfilResponse;
import com.example.backend.dto.ProfilUpdateRequest;
import com.example.backend.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profil")
public class ProfilController {

    @Autowired
    private UtilisateurService utilisateurService;

    // GET /profil → consulter les informations du profil de l'utilisateur connecté
    @GetMapping
    public ResponseEntity<ProfilResponse> getProfil(Authentication authentication) {
        return ResponseEntity.ok(utilisateurService.getProfil(authentication.getName()));
    }

    // PUT /profil → modifier les informations du profil de l'utilisateur connecté
    @PutMapping
    public ResponseEntity<ProfilResponse> updateProfil(
            Authentication authentication,
            @Valid @RequestBody ProfilUpdateRequest request) {
        return ResponseEntity.ok(utilisateurService.updateProfil(authentication.getName(), request));
    }
}
