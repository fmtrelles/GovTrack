package com.GovTrack.app.controller;

import com.GovTrack.app.dto.AprobacionDTO;
import com.GovTrack.app.dto.ObservacionDTO;
import com.GovTrack.app.dto.RequerimientoRegistroDTO;
import com.GovTrack.app.dto.RequerimientoRespuestaDTO;
import com.GovTrack.app.dto.SeguimientoRespuestaDTO;
import com.GovTrack.app.service.RequerimientoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requerimientos")
public class RequerimientoController {

    private final RequerimientoService requerimientoService;

    public RequerimientoController(
            RequerimientoService requerimientoService) {
        this.requerimientoService = requerimientoService;
    }

    @PostMapping
    public ResponseEntity<RequerimientoRespuestaDTO> registrar(
            @Valid @RequestBody RequerimientoRegistroDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(requerimientoService.registrar(dto, autenticacion));
    }

    @GetMapping
    public ResponseEntity<List<RequerimientoRespuestaDTO>> listar(
            Authentication autenticacion,
            @RequestParam(required = false) Long estadoId) {

        return ResponseEntity.ok(
                requerimientoService.listar(autenticacion, estadoId)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<RequerimientoRespuestaDTO> buscarPorId(
            @PathVariable Long id,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.buscarPorId(id, autenticacion)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<RequerimientoRespuestaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody RequerimientoRegistroDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.actualizar(id, dto, autenticacion)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Authentication autenticacion) {

        requerimientoService.eliminar(id, autenticacion);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/seguimientos")
    public ResponseEntity<List<SeguimientoRespuestaDTO>> listarSeguimientos(
            @PathVariable Long id,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.listarSeguimientos(id, autenticacion)
        );
    }

    @PatchMapping("/{id}/aprobar")
    public ResponseEntity<RequerimientoRespuestaDTO> aprobar(
            @PathVariable Long id,
            @Valid @RequestBody AprobacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.aprobar(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/observar")
    public ResponseEntity<RequerimientoRespuestaDTO> observar(
            @PathVariable Long id,
            @Valid @RequestBody ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.observar(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/revisar")
    public ResponseEntity<RequerimientoRespuestaDTO> revisar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.revisar(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/iniciar-atencion")
    public ResponseEntity<RequerimientoRespuestaDTO> iniciarAtencion(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.iniciarAtencion(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/finalizar-atencion")
    public ResponseEntity<RequerimientoRespuestaDTO> finalizarAtencion(
            @PathVariable Long id,
            @Valid @RequestBody ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.finalizarAtencion(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/cerrar")
    public ResponseEntity<RequerimientoRespuestaDTO> cerrar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.cerrar(id, dto, autenticacion)
        );
    }

    @PatchMapping("/{id}/anular")
    public ResponseEntity<RequerimientoRespuestaDTO> anular(
            @PathVariable Long id,
            @Valid @RequestBody ObservacionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                requerimientoService.anular(id, dto, autenticacion)
        );
    }
}