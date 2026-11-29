package com.example.backend.service;

import com.example.backend.exception.ConflictException;
import com.example.backend.model.Role;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.controller.RegisterLecteurRequest;
import com.example.backend.security.model.AppRole;
import com.example.backend.security.service.AppUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UtilisateurService {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private AppUserDetailsService appUserDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
        utilisateur.setMotDePasse(passwordEncoder.encode(request.getMotDePasse()));
        utilisateur.setRole(Role.LECTEUR);

        return utilisateurRepository.save(utilisateur);
    }
}
