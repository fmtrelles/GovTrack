package com.GovTrack.app.service;

import com.GovTrack.app.dto.OpcionDTO;
import com.GovTrack.app.dto.RolRespuestaDTO;
import com.GovTrack.app.dto.UsuarioAdministracionDTO;
import com.GovTrack.app.dto.UsuarioRespuestaDTO;
import com.GovTrack.app.exception.RecursoNoEncontradoException;
import com.GovTrack.app.model.Area;
import com.GovTrack.app.model.Rol;
import com.GovTrack.app.model.Usuario;
import com.GovTrack.app.repository.AreaRepository;
import com.GovTrack.app.repository.RequerimientoRepository;
import com.GovTrack.app.repository.RolRepository;
import com.GovTrack.app.repository.SeguimientoRequerimientoRepository;
import com.GovTrack.app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AreaRepository areaRepository;
    private final RolRepository rolRepository;
    private final RequerimientoRepository requerimientoRepository;
    private final SeguimientoRequerimientoRepository seguimientoRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            AreaRepository areaRepository,
            RolRepository rolRepository,
            RequerimientoRepository requerimientoRepository,
            SeguimientoRequerimientoRepository seguimientoRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.areaRepository = areaRepository;
        this.rolRepository = rolRepository;
        this.requerimientoRepository = requerimientoRepository;
        this.seguimientoRepository = seguimientoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<UsuarioRespuestaDTO> listar() {
        return usuarioRepository.findAllByOrderByApellidosAscNombresAsc()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public UsuarioRespuestaDTO buscarPorId(Long id) {
        return convertirARespuesta(obtenerUsuario(id));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<RolRespuestaDTO> listarRoles() {
        return rolRepository.findByActivoTrueOrderByNombreAsc()
                .stream()
                .map(rol -> RolRespuestaDTO.builder()
                        .id(rol.getId())
                        .nombre(rol.getNombre())
                        .descripcion(rol.getDescripcion())
                        .build())
                .toList();
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<OpcionDTO> listarResponsables() {
        return usuarioRepository.buscarResponsablesActivos()
                .stream()
                .map(usuario -> new OpcionDTO(
                        usuario.getId(),
                        usuario.getNombres() + " " + usuario.getApellidos()
                                + " - " + usuario.getArea().getNombre()
                ))
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public UsuarioRespuestaDTO registrar(UsuarioAdministracionDTO dto) {
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña es obligatoria para un usuario nuevo"
            );
        }

        Usuario usuario = new Usuario();

        aplicarDatos(usuario, dto);

        return convertirARespuesta(usuarioRepository.saveAndFlush(usuario));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public UsuarioRespuestaDTO actualizar(
            Long id,
            UsuarioAdministracionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(id);

        if (esUsuarioActual(usuario, autenticacion)) {
            validarCambiosPropios(dto);
        }

        aplicarDatos(usuario, dto);

        return convertirARespuesta(usuarioRepository.saveAndFlush(usuario));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public void eliminar(Long id, Authentication autenticacion) {
        Usuario usuario = obtenerUsuario(id);

        if (esUsuarioActual(usuario, autenticacion)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes eliminar tu propia cuenta"
            );
        }

        if (requerimientoRepository.existsBySolicitante_IdOrResponsable_Id(id, id)
                || seguimientoRepository.existsByUsuario_Id(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El usuario tiene requerimientos asociados. Desactívalo en lugar de eliminarlo"
            );
        }

        usuarioRepository.delete(usuario);
        usuarioRepository.flush();
    }

    private void aplicarDatos(Usuario usuario, UsuarioAdministracionDTO dto) {
        String correo = dto.getCorreo().trim().toLowerCase(Locale.ROOT);

        boolean correoDuplicado = usuarioRepository.findByCorreoIgnoreCase(correo)
                .filter(item -> !item.getId().equals(usuario.getId()))
                .isPresent();

        if (correoDuplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
        }

        Area area = areaRepository.findById(dto.getAreaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El área seleccionada no existe"
                ));

        boolean cambiaDeArea = usuario.getArea() == null
                || !usuario.getArea().getId().equals(area.getId());

        if (cambiaDeArea && !Boolean.TRUE.equals(area.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El área seleccionada está inactiva"
            );
        }

        Set<Rol> roles = new HashSet<>(rolRepository.findAllById(dto.getRolIds()));

        if (roles.size() != dto.getRolIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uno de los roles seleccionados no existe"
            );
        }

        if (roles.stream().anyMatch(rol -> !Boolean.TRUE.equals(rol.getActivo()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uno de los roles seleccionados está inactivo"
            );
        }

        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            validarLongitudPassword(dto.getPassword());
            usuario.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        usuario.setNombres(dto.getNombres().trim());
        usuario.setApellidos(dto.getApellidos().trim());
        usuario.setCorreo(correo);
        usuario.setArea(area);
        usuario.setActivo(dto.getActivo());
        usuario.setRoles(roles);
    }

    private void validarCambiosPropios(UsuarioAdministracionDTO dto) {
        if (!Boolean.TRUE.equals(dto.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes desactivar tu propia cuenta"
            );
        }

        boolean conservaAdministrador = rolRepository
                .findAllById(dto.getRolIds())
                .stream()
                .anyMatch(rol -> "ADMINISTRADOR".equalsIgnoreCase(rol.getNombre()));

        if (!conservaAdministrador) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes quitarte el rol ADMINISTRADOR"
            );
        }
    }

    private boolean esUsuarioActual(
            Usuario usuario,
            Authentication autenticacion) {

        return autenticacion != null
                && usuario.getCorreo().equalsIgnoreCase(autenticacion.getName());
    }

    private void validarLongitudPassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña supera el límite de 72 bytes"
            );
        }
    }

    private Usuario obtenerUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con ID " + id
                ));
    }

    private UsuarioRespuestaDTO convertirARespuesta(Usuario usuario) {
        List<Rol> roles = usuario.getRoles()
                .stream()
                .sorted(Comparator.comparing(Rol::getNombre))
                .toList();

        return UsuarioRespuestaDTO.builder()
                .id(usuario.getId())
                .nombres(usuario.getNombres())
                .apellidos(usuario.getApellidos())
                .correo(usuario.getCorreo())
                .activo(usuario.getActivo())
                .areaId(usuario.getArea().getId())
                .area(usuario.getArea().getNombre())
                .rolIds(roles.stream().map(Rol::getId).toList())
                .roles(roles.stream().map(Rol::getNombre).toList())
                .build();
    }
}