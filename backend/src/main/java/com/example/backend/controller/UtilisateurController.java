package com.example.backend.controller;

import com.example.backend.dto.RoleUpdateRequest;
import com.example.backend.dto.UtilisateurAdminResponse;
import com.example.backend.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/utilisateurs")
public class UtilisateurController {

    @Autowired
    private UtilisateurService utilisateurService;

    // GET /utilisateurs → liste des utilisateurs (ADMIN)
    @GetMapping
    public ResponseEntity<List<UtilisateurAdminResponse>> getAllUtilisateurs() {
        return ResponseEntity.ok(utilisateurService.getAllUtilisateurs());
    }

    // GET /utilisateurs/admins → détails des administrateurs (LECTEUR ou ADMIN)
    @GetMapping("/admins")
    public ResponseEntity<List<UtilisateurAdminResponse>> getAdmins() {
        return ResponseEntity.ok(utilisateurService.getAdminsDetails());
    }

    // PATCH /utilisateurs/{id}/role → promouvoir ou rétrograder un utilisateur (ADMIN)
    @PatchMapping("/{id}/role")
    public ResponseEntity<UtilisateurAdminResponse> changerRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleUpdateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                utilisateurService.changerRole(id, request.getRole(), authentication.getName()));
    }
}
