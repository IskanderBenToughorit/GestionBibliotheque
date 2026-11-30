package com.example.backend.controller;

import com.example.backend.dto.CategorieRequest;
import com.example.backend.dto.MessageResponse;
import com.example.backend.model.Categorie;
import com.example.backend.service.CategorieService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategorieController {

    @Autowired
    private CategorieService categorieService;

    // GET /categories → toutes les catégories (ADMIN et LECTEUR)
    @GetMapping
    public ResponseEntity<List<Categorie>> getCategories() {
        return ResponseEntity.ok(categorieService.getAllCategories());
    }

    // GET /categories/{id} → une catégorie (ADMIN et LECTEUR)
    @GetMapping("/{id}")
    public ResponseEntity<Categorie> getCategorie(@PathVariable Long id) {
        return ResponseEntity.ok(categorieService.getCategorie(id));
    }

    // POST /categories → créer une catégorie (ADMIN)
    @PostMapping
    public ResponseEntity<Categorie> creer(@Valid @RequestBody CategorieRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categorieService.creerCategorie(request));
    }

    // PUT /categories/{id} → modifier une catégorie (ADMIN)
    @PutMapping("/{id}")
    public ResponseEntity<Categorie> modifier(@PathVariable Long id,
                                              @Valid @RequestBody CategorieRequest request) {
        return ResponseEntity.ok(categorieService.modifierCategorie(id, request));
    }

    // DELETE /categories/{id} → supprimer une catégorie (ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> supprimer(@PathVariable Long id) {
        categorieService.supprimerCategorie(id);
        return ResponseEntity.ok(new MessageResponse("Catégorie supprimée avec succès"));
    }
}