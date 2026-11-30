package com.example.backend.controller;

import com.example.backend.dto.LivreDetailResponse;
import com.example.backend.dto.LivreDisponibiliteResponse;
import com.example.backend.dto.LivreRequest;
import com.example.backend.dto.MessageResponse;
import com.example.backend.service.LivreService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    // POST /livres → créer un livre (ADMIN)
    @PostMapping
    public ResponseEntity<LivreDetailResponse> creer(@Valid @RequestBody LivreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(livreService.creerLivre(request));
    }

    // PUT /livres/{id} → modifier un livre (ADMIN)
    @PutMapping("/{id}")
    public ResponseEntity<LivreDetailResponse> modifier(@PathVariable Long id,
                                                        @Valid @RequestBody LivreRequest request) {
        return ResponseEntity.ok(livreService.modifierLivre(id, request));
    }

    // DELETE /livres/{id} → supprimer un livre (ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> supprimer(@PathVariable Long id) {
        livreService.supprimerLivre(id);
        return ResponseEntity.ok(new MessageResponse("Livre supprimé avec succès"));
    }
}