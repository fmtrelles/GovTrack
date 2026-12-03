package com.GovTrack.app.controller;

import com.GovTrack.app.dto.AreaRegistroDTO;
import com.GovTrack.app.dto.AreaRespuestaDTO;
import com.GovTrack.app.service.AreaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/areas")
public class AreaController {

    private final AreaService areaService;

    public AreaController(AreaService areaService) {
        this.areaService = areaService;
    }

    @GetMapping
    public ResponseEntity<List<AreaRespuestaDTO>> listar() {
        return ResponseEntity.ok(areaService.listar());
    }

    @GetMapping("/activas")
    public ResponseEntity<List<AreaRespuestaDTO>> listarActivas() {
        return ResponseEntity.ok(areaService.listarActivas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AreaRespuestaDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(areaService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<AreaRespuestaDTO> registrar(
            @Valid @RequestBody AreaRegistroDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(areaService.registrar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AreaRespuestaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody AreaRegistroDTO dto) {

        return ResponseEntity.ok(areaService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        areaService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}