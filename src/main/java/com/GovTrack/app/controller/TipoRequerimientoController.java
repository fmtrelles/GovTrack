package com.GovTrack.app.controller;

import com.GovTrack.app.dto.TipoRequerimientoRegistroDTO;
import com.GovTrack.app.dto.TipoRequerimientoRespuestaDTO;
import com.GovTrack.app.service.TipoRequerimientoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-requerimiento")
public class TipoRequerimientoController {

    private final TipoRequerimientoService tipoService;

    public TipoRequerimientoController(TipoRequerimientoService tipoService) {
        this.tipoService = tipoService;
    }

    @GetMapping
    public ResponseEntity<List<TipoRequerimientoRespuestaDTO>> listar() {
        return ResponseEntity.ok(tipoService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TipoRequerimientoRespuestaDTO> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(tipoService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<TipoRequerimientoRespuestaDTO> registrar(
            @Valid @RequestBody TipoRequerimientoRegistroDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tipoService.registrar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TipoRequerimientoRespuestaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody TipoRequerimientoRegistroDTO dto) {

        return ResponseEntity.ok(tipoService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        tipoService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}