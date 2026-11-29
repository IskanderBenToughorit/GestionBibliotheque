package com.example.backend.service;

import com.example.backend.exception.ConflictException;
import com.example.backend.model.Role;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.controller.RegisterLecteurRequest;
import com.example.backend.security.service.AppUserDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UtilisateurServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private AppUserDetailsService appUserDetailsService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UtilisateurService utilisateurService;

    @Test
    void registerLecteurCreatesUtilisateurAndAppUser() {
        RegisterLecteurRequest request = new RegisterLecteurRequest();
        request.setNom("Karimi");
        request.setEmail("karimi@email.com");
        request.setMotDePasse("secret123");

        when(utilisateurRepository.existsByEmail("karimi@email.com")).thenReturn(false);
        when(appUserDetailsService.existsByUsername("karimi@email.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encodedSecret");
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(inv -> inv.getArgument(0));

        Utilisateur saved = utilisateurService.registerLecteur(request);

        assertEquals("Karimi", saved.getNom());
        assertEquals("karimi@email.com", saved.getEmail());
        assertEquals("encodedSecret", saved.getMotDePasse());
        assertEquals(Role.LECTEUR, saved.getRole());
        verify(appUserDetailsService).saveUser("karimi@email.com", "secret123", "LECTEUR");
        verify(utilisateurRepository).save(any(Utilisateur.class));
    }

    @Test
    void registerLecteurThrowsConflictWhenEmailAlreadyExists() {
        RegisterLecteurRequest request = new RegisterLecteurRequest();
        request.setNom("Karimi");
        request.setEmail("karimi@email.com");
        request.setMotDePasse("secret123");

        when(utilisateurRepository.existsByEmail("karimi@email.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> utilisateurService.registerLecteur(request));
        verify(appUserDetailsService, never()).saveUser(any(), any(), any());
        verify(utilisateurRepository, never()).save(any());
    }
}
