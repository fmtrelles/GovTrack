package com.GovTrack.app.controller;

import com.GovTrack.app.dto.OpcionDTO;
import com.GovTrack.app.dto.RolRespuestaDTO;
import com.GovTrack.app.dto.UsuarioAdministracionDTO;
import com.GovTrack.app.dto.UsuarioRespuestaDTO;
import com.GovTrack.app.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public ResponseEntity<List<UsuarioRespuestaDTO>> listar() {
        return ResponseEntity.ok(usuarioService.listar());
    }

    @GetMapping("/roles")
    public ResponseEntity<List<RolRespuestaDTO>> listarRoles() {
        return ResponseEntity.ok(usuarioService.listarRoles());
    }

    @GetMapping("/responsables")
    public ResponseEntity<List<OpcionDTO>> listarResponsables() {
        return ResponseEntity.ok(usuarioService.listarResponsables());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioRespuestaDTO> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<UsuarioRespuestaDTO> registrar(
            @Valid @RequestBody UsuarioAdministracionDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuarioService.registrar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioRespuestaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioAdministracionDTO dto,
            Authentication autenticacion) {

        return ResponseEntity.ok(
                usuarioService.actualizar(id, dto, autenticacion)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Authentication autenticacion) {

        usuarioService.eliminar(id, autenticacion);

        return ResponseEntity.noContent().build();
    }
}