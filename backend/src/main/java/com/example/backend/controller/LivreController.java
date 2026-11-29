package com.example.backend.controller;

import com.example.backend.dto.LivreDetailResponse;
import com.example.backend.dto.LivreDisponibiliteResponse;
import com.example.backend.service.LivreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/livres")
public class LivreController {

    @Autowired
    private LivreService livreService;

    // GET /livres                           → tous les livres
    // GET /livres?motCle=petit              → recherche par titre ou auteur
    // GET /livres?auteur=orwell             → filtre par auteur
    // GET /livres?categorie=roman           → filtre par catégorie
    // GET /livres?disponible=true           → uniquement les livres disponibles
    // GET /livres?motCle=x&categorie=y&disponible=true  → combinaison
    @GetMapping
    public ResponseEntity<List<LivreDisponibiliteResponse>> getLivres(
            @RequestParam(required = false) String motCle,
            @RequestParam(required = false) String auteur,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) Boolean disponible) {

        // Si aucun filtre n'est fourni, on retourne tout
        if (motCle == null && auteur == null && categorie == null && disponible == null) {
            return ResponseEntity.ok(livreService.getAllLivresAvecDisponibilite());
        }

        return ResponseEntity.ok(livreService.rechercherLivres(motCle, auteur, categorie, disponible));
    }

    // GET /livres/{id} → détail d'un livre (ISBN, résumé, catégorie, stock)
    @GetMapping("/{id}")
    public ResponseEntity<LivreDetailResponse> getLivreDetail(@PathVariable Long id) {
        return ResponseEntity.ok(livreService.getLivreDetail(id));
    }
}
