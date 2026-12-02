package com.example.backend.security.controller;

import com.example.backend.dto.AuthResponse;
import com.example.backend.dto.MessageResponse;
import com.example.backend.exception.ConflictException;
import com.example.backend.security.service.AppUserDetailsService;
import com.example.backend.security.tokenisation.JwtUtil;
import com.example.backend.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final AppUserDetailsService appUserDetailsService;
    private final UtilisateurService utilisateurService;

    // Injection via le constructeur
    @Autowired
    public AuthController(AuthenticationManager authManager,
                          JwtUtil jwtUtil,
                          AppUserDetailsService appUserDetailsService,
                          UtilisateurService utilisateurService) {
        this.authManager = authManager;
        this.jwtUtil = jwtUtil;
        this.appUserDetailsService = appUserDetailsService;
        this.utilisateurService = utilisateurService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        UserDetails user = appUserDetailsService.loadUserByUsername(request.getUsername());
        String token = jwtUtil.generateToken(user);
        String role = user.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        String nomComplet = utilisateurService.getProfil(user.getUsername()).getNom();
        String prenom = utilisateurService.getProfil(user.getUsername()).getPrenom();
        if (prenom != null && !prenom.isBlank()) {
            nomComplet = prenom + " " + nomComplet;
        }

        return ResponseEntity.ok(new AuthResponse(token, user.getUsername(), role, nomComplet));
    }

    @PostMapping("/register")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody AuthRequest request) {
        if (appUserDetailsService.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username déjà utilisé");
        }
        appUserDetailsService.saveUser(request.getUsername(), request.getPassword(), request.getRole());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Utilisateur créé avec succès"));
    }

    @PostMapping("/register/lecteur")
    public ResponseEntity<MessageResponse> registerLecteur(@Valid @RequestBody RegisterLecteurRequest request) {
        utilisateurService.registerLecteur(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Compte lecteur créé avec succès"));
    }
}
