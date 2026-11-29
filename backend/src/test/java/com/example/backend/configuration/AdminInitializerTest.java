package com.example.backend.configuration;

import com.example.backend.security.model.AppRole;
import com.example.backend.security.model.AppUser;
import com.example.backend.security.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminInitializer adminInitializer;

    @Test
    void createsAdminWhenNotExists() {
        when(appUserRepository.existsByUsername("admin")).thenReturn(false);
        when(passwordEncoder.encode("admin123")).thenReturn("encodedAdmin");

        adminInitializer.run();

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        assertEquals("admin", captor.getValue().getUsername());
        assertEquals("encodedAdmin", captor.getValue().getPassword());
        assertEquals(AppRole.ADMIN, captor.getValue().getRole());
    }

    @Test
    void doesNotDuplicateAdminWhenAlreadyExists() {
        when(appUserRepository.existsByUsername("admin")).thenReturn(true);

        adminInitializer.run();

        verify(appUserRepository, never()).save(any());
    }
}
