package com.example.backend.security.controller;

import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @BeforeEach
    void setUp() {
        appUserRepository.deleteAll();
        utilisateurRepository.findByEmail("lecteur.test@email.com")
                .ifPresent(utilisateurRepository::delete);
    }

    @Test
    void registerAndLoginFlowWithHttpStatuses() throws Exception {
        String registerBody = """
                {
                  "username": "admin1",
                  "password": "password123",
                  "role": "ADMIN"
                }
                """;

        // 201 Created (seul un ADMIN peut créer un compte avec un rôle)
        mockMvc.perform(post("/auth/register")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Utilisateur créé avec succès"));

        // 409 Conflict (username déjà utilisé)
        mockMvc.perform(post("/auth/register")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Username déjà utilisé"));

        // 400 Bad Request (validation DTO)
        String invalidBody = """
                {
                  "username": "",
                  "password": ""
                }
                """;
        mockMvc.perform(post("/auth/register")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.username").exists());

        // 200 OK (login valide)
        String loginBody = """
                {
                  "username": "admin1",
                  "password": "password123"
                }
                """;
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // 401 Unauthorized (mauvais mot de passe)
        String wrongPasswordBody = """
                {
                  "username": "admin1",
                  "password": "wrongpassword"
                }
                """;
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPasswordBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 401 Unauthorized (route protégée sans token)
        mockMvc.perform(get("/livres"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerLecteurAndLoginFlow() throws Exception {
        String registerLecteurBody = """
                {
                  "nom": "Karimi",
                  "email": "lecteur.test@email.com",
                  "motDePasse": "secret123"
                }
                """;

        // 201 Created
        mockMvc.perform(post("/auth/register/lecteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerLecteurBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Compte lecteur créé avec succès"));

        // 409 Conflict (email déjà utilisé)
        mockMvc.perform(post("/auth/register/lecteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerLecteurBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 400 Bad Request (email invalide)
        String invalidLecteurBody = """
                {
                  "nom": "",
                  "email": "pas-un-email",
                  "motDePasse": "123"
                }
                """;
        mockMvc.perform(post("/auth/register/lecteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidLecteurBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 200 OK (le lecteur peut se connecter avec son email et mot de passe)
        String loginBody = """
                {
                  "username": "lecteur.test@email.com",
                  "password": "secret123"
                }
                """;
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginReturnsTokenUsernameAndRole() throws Exception {
        String registerLecteurBody = """
                {
                  "nom": "Karimi",
                  "email": "lecteur.test@email.com",
                  "motDePasse": "secret123"
                }
                """;
        mockMvc.perform(post("/auth/register/lecteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerLecteurBody))
                .andExpect(status().isCreated());

        String loginBody = """
                {
                  "username": "lecteur.test@email.com",
                  "password": "secret123"
                }
                """;
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("lecteur.test@email.com"))
                .andExpect(jsonPath("$.role").value("LECTEUR"));
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        mockMvc.perform(get("/livres")
                        .header("Authorization", "Bearer faux.token.ici"))
                .andExpect(status().isUnauthorized());
    }
}