package com.example.backend.security.service;

import com.example.backend.security.model.AppRole;
import com.example.backend.security.model.AppUser;
import com.example.backend.security.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppUserServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AppUserService appUserService;

    @Test
    void saveUserEncodesPasswordAndSavesRole() {
        when(passwordEncoder.encode("plain123")).thenReturn("encoded123");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        AppUser saved = appUserService.saveUser("bob", "plain123", "LECTEUR");

        assertEquals("bob", saved.getUsername());
        assertEquals("encoded123", saved.getPassword());
        assertEquals(AppRole.LECTEUR, saved.getRole());
        verify(appUserRepository).save(any(AppUser.class));
    }

    @Test
    void existsByUsernameReturnsTrueWhenPresent() {
        when(appUserRepository.findByUsername("bob")).thenReturn(Optional.of(new AppUser()));

        assertTrue(appUserService.existsByUsername("bob"));
    }

    @Test
    void loadByUsernameDelegatesToRepository() {
        AppUser user = new AppUser();
        user.setUsername("bob");
        when(appUserRepository.findByUsername("bob")).thenReturn(Optional.of(user));

        Optional<AppUser> result = appUserService.loadByUsername("bob");

        assertTrue(result.isPresent());
        assertEquals("bob", result.get().getUsername());
    }
}
