package com.GovTrack.app.controller;

import com.GovTrack.app.dto.PrioridadRegistroDTO;
import com.GovTrack.app.dto.PrioridadRespuestaDTO;
import com.GovTrack.app.service.PrioridadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/prioridades")
public class PrioridadController {

    private final PrioridadService prioridadService;

    public PrioridadController(PrioridadService prioridadService) {
        this.prioridadService = prioridadService;
    }

    @GetMapping
    public ResponseEntity<List<PrioridadRespuestaDTO>> listar() {
        return ResponseEntity.ok(prioridadService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PrioridadRespuestaDTO> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(prioridadService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<PrioridadRespuestaDTO> registrar(
            @Valid @RequestBody PrioridadRegistroDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prioridadService.registrar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PrioridadRespuestaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PrioridadRegistroDTO dto) {

        return ResponseEntity.ok(prioridadService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        prioridadService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}