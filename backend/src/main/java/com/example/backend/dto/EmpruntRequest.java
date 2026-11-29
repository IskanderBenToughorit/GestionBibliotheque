package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;

public class EmpruntRequest {

    @NotNull(message = "L'identifiant du livre est obligatoire")
    private Long livreId;

    public Long getLivreId() {
        return livreId;
    }

    public void setLivreId(Long livreId) {
        this.livreId = livreId;
    }
}
