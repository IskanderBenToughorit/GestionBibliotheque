package com.example.backend.service;

import com.example.backend.dto.ProfilResponse;
import com.example.backend.dto.ProfilUpdateRequest;
import com.example.backend.dto.UtilisateurAdminResponse;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Role;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.controller.RegisterLecteurRequest;
import com.example.backend.security.model.AppRole;
import com.example.backend.security.model.AppUser;
import com.example.backend.security.repository.AppUserRepository;
import com.example.backend.security.service.AppUserDetailsService;
import com.example.backend.security.tokenisation.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UtilisateurService {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private AppUserDetailsService appUserDetailsService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    // Inscription d'un lecteur (nom, email, mot de passe)
    @Transactional
    public Utilisateur registerLecteur(RegisterLecteurRequest request) {
        if (utilisateurRepository.existsByEmail(request.getEmail())
                || appUserDetailsService.existsByUsername(request.getEmail())) {
            throw new ConflictException("Un compte avec cet email existe déjà");
        }

        // Création du compte de sécurité (username = email, rôle = LECTEUR)
        appUserDetailsService.saveUser(
                request.getEmail(),
                request.getMotDePasse(),
                AppRole.LECTEUR.name()
        );

        // Création de l'utilisateur métier
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(request.getNom());
        utilisateur.setEmail(request.getEmail());
        utilisateur.setTel(request.getTel() != null ? request.getTel().trim() : null);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.getMotDePasse()));
        utilisateur.setRole(Role.LECTEUR);

        return utilisateurRepository.save(utilisateur);
    }

    // Consultation du profil de l'utilisateur connecté
    public ProfilResponse getProfil(String currentUsername) {
        return utilisateurRepository.findByEmail(currentUsername)
                .map(u -> toProfilResponse(u, null))
                .orElseGet(() -> {
                    AppUser appUser = appUserRepository.findByUsername(currentUsername)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Utilisateur introuvable : " + currentUsername));
                    ProfilResponse dto = new ProfilResponse();
                    dto.setId(appUser.getId());
                    dto.setNom(appUser.getUsername());
                    dto.setEmail(appUser.getUsername());
                    dto.setRole(appUser.getRole().name());
                    return dto;
                });
    }

    // Modification du profil de l'utilisateur connecté
    @Transactional
    public ProfilResponse updateProfil(String currentUsername, ProfilUpdateRequest request) {
        String nouvelEmail = request.getEmail().trim();
        boolean emailModifie = !nouvelEmail.equals(currentUsername);

        AppUser appUser = appUserRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Compte utilisateur introuvable : " + currentUsername));

        if (emailModifie) {
            if (utilisateurRepository.existsByEmail(nouvelEmail)
                    || appUserRepository.existsByUsername(nouvelEmail)) {
                throw new ConflictException("Cet email ou identifiant est déjà utilisé");
            }
        }

        // Validation et mise à jour optionnelle du mot de passe
        String encodedNewPassword = null;
        if (request.getNouveauMotDePasse() != null && !request.getNouveauMotDePasse().isBlank()) {
            if (request.getNouveauMotDePasse().length() < 6) {
                throw new BadRequestException(
                        "Le nouveau mot de passe doit contenir au moins 6 caractères");
            }
            if (request.getMotDePasseActuel() == null
                    || !passwordEncoder.matches(request.getMotDePasseActuel(), appUser.getPassword())) {
                throw new BadRequestException("Le mot de passe actuel est incorrect");
            }
            encodedNewPassword = passwordEncoder.encode(request.getNouveauMotDePasse());
            appUser.setPassword(encodedNewPassword);
        }

        if (emailModifie) {
            appUser.setUsername(nouvelEmail);
        }
        appUserRepository.save(appUser);

        Utilisateur utilisateur = utilisateurRepository.findByEmail(currentUsername)
                .orElseGet(() -> {
                    Utilisateur nouveau = new Utilisateur();
                    nouveau.setEmail(nouvelEmail);
                    nouveau.setMotDePasse(appUser.getPassword());
                    nouveau.setRole(Role.valueOf(appUser.getRole().name()));
                    return nouveau;
                });

        utilisateur.setNom(request.getNom().trim());
        utilisateur.setPrenom(request.getPrenom() != null ? request.getPrenom().trim() : null);
        utilisateur.setTel(request.getTel() != null ? request.getTel().trim() : null);
        utilisateur.setEmail(nouvelEmail);
        if (encodedNewPassword != null) {
            utilisateur.setMotDePasse(encodedNewPassword);
        }

        utilisateur = utilisateurRepository.save(utilisateur);

        // Si l'identifiant (email) a changé, on régénère un JWT valide pour conserver la session
        String newToken = null;
        if (emailModifie) {
            UserDetails userDetails = appUserDetailsService.loadUserByUsername(nouvelEmail);
            newToken = jwtUtil.generateToken(userDetails);
        }

        return toProfilResponse(utilisateur, newToken);
    }

    // Liste de tous les utilisateurs (ADMIN)
    public List<UtilisateurAdminResponse> getAllUtilisateurs() {
        return appUserRepository.findAll()
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    // Détails publics des administrateurs (accessible aux lecteurs)
    public List<UtilisateurAdminResponse> getAdminsDetails() {
        return appUserRepository.findAll()
                .stream()
                .filter(u -> u.getRole() == AppRole.ADMIN)
                .map(this::toAdminResponse)
                .toList();
    }

    // Promouvoir un lecteur en ADMIN ou rétrograder un ADMIN en LECTEUR
    @Transactional
    public UtilisateurAdminResponse changerRole(Long appUserId, String targetRole, String currentAdminUsername) {
        if (targetRole == null || targetRole.isBlank()) {
            throw new BadRequestException("Le rôle est obligatoire");
        }

        AppRole nouveauRole;
        try {
            nouveauRole = AppRole.valueOf(targetRole.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Rôle invalide : \"" + targetRole
                    + "\" (valeurs possibles : ADMIN, LECTEUR)");
        }

        AppUser appUser = appUserRepository.findById(appUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l'id : " + appUserId));

        if (appUser.getUsername().equals(currentAdminUsername) && nouveauRole == AppRole.LECTEUR) {
            throw new ConflictException(
                    "Vous ne pouvez pas rétrograder votre propre compte administrateur");
        }

        appUser.setRole(nouveauRole);
        appUser = appUserRepository.save(appUser);

        // Synchroniser le rôle dans la table métier utilisateur si la ligne existe
        utilisateurRepository.findByEmail(appUser.getUsername()).ifPresent(u -> {
            u.setRole(Role.valueOf(nouveauRole.name()));
            utilisateurRepository.save(u);
        });

        return toAdminResponse(appUser);
    }

    private UtilisateurAdminResponse toAdminResponse(AppUser appUser) {
        UtilisateurAdminResponse dto = new UtilisateurAdminResponse();
        dto.setId(appUser.getId());
        dto.setUsername(appUser.getUsername());
        dto.setRole(appUser.getRole().name());

        utilisateurRepository.findByEmail(appUser.getUsername()).ifPresentOrElse(
                u -> {
                    dto.setNom(u.getNom());
                    dto.setPrenom(u.getPrenom());
                    dto.setTel(u.getTel());
                },
                () -> dto.setNom(appUser.getUsername())
        );

        return dto;
    }

    private ProfilResponse toProfilResponse(Utilisateur utilisateur, String token) {
        ProfilResponse dto = new ProfilResponse();
        dto.setId(utilisateur.getId());
        dto.setNom(utilisateur.getNom());
        dto.setPrenom(utilisateur.getPrenom());
        dto.setEmail(utilisateur.getEmail());
        dto.setTel(utilisateur.getTel());
        dto.setRole(utilisateur.getRole().name());
        dto.setToken(token);
        return dto;
    }
}
