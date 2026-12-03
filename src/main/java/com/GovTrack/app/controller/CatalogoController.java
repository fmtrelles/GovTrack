package com.GovTrack.app.controller;

import com.GovTrack.app.dto.CatalogosRespuestaDTO;
import com.GovTrack.app.service.CatalogoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogos")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping
    public ResponseEntity<CatalogosRespuestaDTO> obtener() {
        return ResponseEntity.ok(catalogoService.obtener());
    }
}