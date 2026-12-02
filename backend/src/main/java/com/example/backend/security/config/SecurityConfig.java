package com.example.backend.security.config;

import com.example.backend.security.service.AppUserDetailsService;
import com.example.backend.security.tokenisation.JwtFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    @Autowired
    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // DaoAuthenticationProvider pour AuthenticationManager
    @Bean
    public DaoAuthenticationProvider authenticationProvider(AppUserDetailsService appUserDetailsService,
                                                            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(appUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(DaoAuthenticationProvider authProvider) {
        return new ProviderManager(authProvider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // Activer le CORS
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()));

        http.csrf(csrf -> csrf.disable());
        http.sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.exceptionHandling(ex -> ex
                // 401 : pas de token ou token invalide
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentification requise\"}");
                })
                // 403 : connecté mais rôle insuffisant
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Accès refusé : droits insuffisants\"}");
                }));

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                // Routes publiques : connexion et inscription d'un lecteur
                .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/register/lecteur").permitAll()
                // Créer un compte en choisissant son rôle : réservé à l'ADMIN
                .requestMatchers(HttpMethod.POST, "/auth/register").hasRole("ADMIN")
                // Livres et catégories : lecture pour tout utilisateur connecté (LECTEUR ou ADMIN)
                .requestMatchers(HttpMethod.GET, "/livres/**", "/categories/**").hasAnyRole("ADMIN", "LECTEUR")
                // Livres et catégories : création, modification, suppression réservées à l'ADMIN
                .requestMatchers("/livres/**", "/categories/**").hasRole("ADMIN")
                // Emprunts : seul un LECTEUR peut emprunter (un ADMIN ne peut pas emprunter)
                .requestMatchers(HttpMethod.POST, "/emprunts").hasRole("LECTEUR")
                // US13 : l'historique personnel est réservé au LECTEUR
                .requestMatchers(HttpMethod.GET, "/emprunts/mes-emprunts").hasRole("LECTEUR")
                // US18 : la liste complète des emprunts est réservée à l'ADMIN
                .requestMatchers(HttpMethod.GET, "/emprunts").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/emprunts/**").hasAnyRole("LECTEUR", "ADMIN")
                // Détails des administrateurs : accessible aux lecteurs et admins
                .requestMatchers(HttpMethod.GET, "/utilisateurs/admins").hasAnyRole("LECTEUR", "ADMIN")
                // Gestion des utilisateurs et rôles : réservée à l'ADMIN
                .requestMatchers("/utilisateurs/**").hasRole("ADMIN")
                // Tout le reste : il suffit d'être connecté
                .anyRequest().authenticated()
        );

        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.addAllowedOrigin("http://localhost:4200");
        configuration.addAllowedMethod("*");
        configuration.addAllowedHeader("*");
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}