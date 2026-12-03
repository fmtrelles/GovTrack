package com.GovTrack.app.service;

import com.GovTrack.app.dto.AprobacionDTO;
import com.GovTrack.app.dto.ObservacionDTO;
import com.GovTrack.app.dto.RequerimientoRegistroDTO;
import com.GovTrack.app.dto.RequerimientoRespuestaDTO;
import com.GovTrack.app.dto.SeguimientoRespuestaDTO;
import com.GovTrack.app.exception.RecursoNoEncontradoException;
import com.GovTrack.app.model.Area;
import com.GovTrack.app.model.EstadoRequerimiento;
import com.GovTrack.app.model.Prioridad;
import com.GovTrack.app.model.Requerimiento;
import com.GovTrack.app.model.SeguimientoRequerimiento;
import com.GovTrack.app.model.TipoRequerimiento;
import com.GovTrack.app.model.Usuario;
import com.GovTrack.app.repository.EstadoRequerimientoRepository;
import com.GovTrack.app.repository.PrioridadRepository;
import com.GovTrack.app.repository.RequerimientoRepository;
import com.GovTrack.app.repository.SeguimientoRequerimientoRepository;
import com.GovTrack.app.repository.TipoRequerimientoRepository;
import com.GovTrack.app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class RequerimientoService {

    private static final String REGISTRADO = "REGISTRADO";
    private static final String DERIVADO = "DERIVADO";
    private static final String EN_REVISION = "EN REVISIÓN";
    private static final String OBSERVADO = "OBSERVADO";
    private static final String EN_ATENCION = "EN ATENCIÓN";
    private static final String ATENDIDO = "ATENDIDO";
    private static final String CERRADO = "CERRADO";
    private static final String ANULADO = "ANULADO";

    private final RequerimientoRepository requerimientoRepository;
    private final TipoRequerimientoRepository tipoRepository;
    private final PrioridadRepository prioridadRepository;
    private final EstadoRequerimientoRepository estadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SeguimientoRequerimientoRepository seguimientoRepository;

    public RequerimientoService(
            RequerimientoRepository requerimientoRepository,
            TipoRequerimientoRepository tipoRepository,
            PrioridadRepository prioridadRepository,
            EstadoRequerimientoRepository estadoRepository,
            UsuarioRepository usuarioRepository,
            SeguimientoRequerimientoRepository seguimientoRepository) {

        this.requerimientoRepository = requerimientoRepository;
        this.tipoRepository = tipoRepository;
        this.prioridadRepository = prioridadRepository;
        this.estadoRepository = estadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.seguimientoRepository = seguimientoRepository;
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO registrar(
            RequerimientoRegistroDTO dto,
            Authentication autenticacion) {

        Usuario solicitante = obtenerUsuario(autenticacion);
        Area area = solicitante.getArea();

        if (area == null || !Boolean.TRUE.equals(area.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El usuario debe pertenecer a un área activa"
            );
        }

        EstadoRequerimiento estadoInicial = obtenerEstado(REGISTRADO);

        Requerimiento requerimiento = Requerimiento.builder()
                .codigo(UUID.randomUUID().toString())
                .estado(estadoInicial)
                .areaSolicitante(area)
                .solicitante(solicitante)
                .build();

        aplicarDatos(requerimiento, dto);

        Requerimiento guardado =
                requerimientoRepository.saveAndFlush(requerimiento);

        guardado.setCodigo(generarCodigo(guardado.getId()));

        registrarSeguimiento(
                guardado,
                null,
                estadoInicial,
                solicitante,
                "Requerimiento registrado"
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(guardado)
        );
    }

    @PreAuthorize("""
            hasAnyRole(
                'SOLICITANTE', 'RESPONSABLE',
                'SUPERVISOR', 'ADMINISTRADOR'
            )
            """)
    @Transactional(readOnly = true)
    public List<RequerimientoRespuestaDTO> listar(
            Authentication autenticacion,
            Long estadoId) {

        Usuario usuario = obtenerUsuario(autenticacion);

        if (estadoId != null && estadoId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del estado debe ser positivo"
            );
        }

        return requerimientoRepository.buscarVisibles(
                        usuario.getId(),
                        puedeVerTodos(autenticacion),
                        tieneRol(autenticacion, "SOLICITANTE"),
                        tieneRol(autenticacion, "RESPONSABLE"),
                        estadoId
                )
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @PreAuthorize("""
            hasAnyRole(
                'SOLICITANTE', 'RESPONSABLE',
                'SUPERVISOR', 'ADMINISTRADOR'
            )
            """)
    @Transactional(readOnly = true)
    public RequerimientoRespuestaDTO buscarPorId(
            Long id,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarConsulta(requerimiento, usuario, autenticacion);

        return convertirARespuesta(requerimiento);
    }

    @PreAuthorize("""
            hasAnyRole(
                'SOLICITANTE', 'RESPONSABLE',
                'SUPERVISOR', 'ADMINISTRADOR'
            )
            """)
    @Transactional(readOnly = true)
    public List<SeguimientoRespuestaDTO> listarSeguimientos(
            Long id,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarConsulta(requerimiento, usuario, autenticacion);

        return seguimientoRepository
                .findByRequerimiento_IdOrderByFechaAscIdAsc(id)
                .stream()
                .map(this::convertirSeguimiento)
                .toList();
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO actualizar(
            Long id,
            RequerimientoRegistroDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarPropietarioOAdministrador(
                requerimiento,
                usuario,
                autenticacion,
                "No tienes permiso para modificar este requerimiento"
        );

        validarEstado(
                requerimiento,
                "Solo se pueden modificar requerimientos registrados u observados",
                REGISTRADO, OBSERVADO
        );

        aplicarDatos(requerimiento, dto);

        if (estaEn(requerimiento, OBSERVADO)) {
            String destino = requerimiento.getResponsable() != null
                    ? DERIVADO
                    : REGISTRADO;

            cambiarEstado(
                    requerimiento,
                    destino,
                    usuario,
                    "Requerimiento subsanado por el solicitante"
            );
        }

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMINISTRADOR')")
    @Transactional
    public void eliminar(Long id, Authentication autenticacion) {
        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarPropietarioOAdministrador(
                requerimiento,
                usuario,
                autenticacion,
                "No tienes permiso para eliminar este requerimiento"
        );

        validarEstado(
                requerimiento,
                "Solo se pueden eliminar requerimientos en estado REGISTRADO",
                REGISTRADO
        );

        seguimientoRepository.eliminarPorRequerimiento(requerimiento.getId());
        requerimientoRepository.delete(requerimiento);
        requerimientoRepository.flush();
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO aprobar(
            Long id,
            AprobacionDTO dto,
            Authentication autenticacion) {

        Usuario supervisor = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarEstado(
                requerimiento,
                "Solo se pueden aprobar requerimientos en estado REGISTRADO",
                REGISTRADO
        );

        if (!tieneRol(autenticacion, "ADMINISTRADOR")
                && esPropietario(requerimiento, supervisor)) {

            throw new AccessDeniedException(
                    "No puedes aprobar un requerimiento registrado por ti"
            );
        }

        Usuario responsable = usuarioRepository
                .findById(dto.getResponsableId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El responsable seleccionado no existe"
                ));

        validarResponsable(responsable);

        requerimiento.setResponsable(responsable);
        requerimiento.setAreaResponsable(responsable.getArea());
        requerimiento.setFechaLimiteAtencion(
                dto.getFechaLimiteAtencion().atTime(23, 59, 59)
        );

        String detalle = "Aprobado y derivado a " + nombreCompleto(responsable)
                + " (" + responsable.getArea().getNombre() + ")";

        String observacion = observacionOpcional(dto.getObservacion());

        cambiarEstado(
                requerimiento,
                DERIVADO,
                supervisor,
                observacion == null ? detalle : detalle + ". " + observacion
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'RESPONSABLE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO observar(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarEstado(
                requerimiento,
                "Solo se pueden observar requerimientos registrados o en revisión",
                REGISTRADO, EN_REVISION
        );

        boolean autorizado = tieneRol(autenticacion, "ADMINISTRADOR")
                || (tieneRol(autenticacion, "SUPERVISOR")
                && estaEn(requerimiento, REGISTRADO))
                || (esResponsableAsignado(requerimiento, usuario, autenticacion)
                && estaEn(requerimiento, EN_REVISION));

        if (!autorizado) {
            throw new AccessDeniedException(
                    "No tienes permiso para observar este requerimiento"
            );
        }

        cambiarEstado(
                requerimiento,
                OBSERVADO,
                usuario,
                observacionObligatoria(dto, "Debes indicar la observación")
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO revisar(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarResponsableOAdministrador(requerimiento, usuario, autenticacion);

        validarEstado(
                requerimiento,
                "Solo se pueden revisar requerimientos derivados",
                DERIVADO
        );

        String observacion = observacionOpcional(dto);

        cambiarEstado(
                requerimiento,
                EN_REVISION,
                usuario,
                observacion == null ? "Requerimiento recibido para revisión" : observacion
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO iniciarAtencion(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarResponsableOAdministrador(requerimiento, usuario, autenticacion);

        validarEstado(
                requerimiento,
                "Solo se puede iniciar la atención de requerimientos en revisión",
                EN_REVISION
        );

        String observacion = observacionOpcional(dto);

        cambiarEstado(
                requerimiento,
                EN_ATENCION,
                usuario,
                observacion == null ? "Se inició la atención del requerimiento" : observacion
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO finalizarAtencion(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        validarResponsableOAdministrador(requerimiento, usuario, autenticacion);

        validarEstado(
                requerimiento,
                "Solo se puede finalizar la atención de requerimientos en atención",
                EN_ATENCION
        );

        cambiarEstado(
                requerimiento,
                ATENDIDO,
                usuario,
                observacionObligatoria(dto, "Describe la atención realizada")
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'SUPERVISOR', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO cerrar(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        boolean autorizado = puedeVerTodos(autenticacion)
                || (tieneRol(autenticacion, "SOLICITANTE")
                && esPropietario(requerimiento, usuario));

        if (!autorizado) {
            throw new AccessDeniedException(
                    "No tienes permiso para cerrar este requerimiento"
            );
        }

        validarEstado(
                requerimiento,
                "Solo se pueden cerrar requerimientos atendidos",
                ATENDIDO
        );

        String observacion = observacionOpcional(dto);

        cambiarEstado(
                requerimiento,
                CERRADO,
                usuario,
                observacion == null ? "Conformidad otorgada y requerimiento cerrado" : observacion
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'SUPERVISOR', 'ADMINISTRADOR')")
    @Transactional
    public RequerimientoRespuestaDTO anular(
            Long id,
            ObservacionDTO dto,
            Authentication autenticacion) {

        Usuario usuario = obtenerUsuario(autenticacion);
        Requerimiento requerimiento = obtenerRequerimiento(id);

        boolean supervisa = puedeVerTodos(autenticacion);

        boolean solicitantePropietario =
                tieneRol(autenticacion, "SOLICITANTE")
                        && esPropietario(requerimiento, usuario);

        if (!supervisa && !solicitantePropietario) {
            throw new AccessDeniedException(
                    "No tienes permiso para anular este requerimiento"
            );
        }

        if (supervisa) {
            validarEstado(
                    requerimiento,
                    "El requerimiento ya no puede anularse en su estado actual",
                    REGISTRADO, DERIVADO, EN_REVISION, OBSERVADO, EN_ATENCION
            );
        } else {
            validarEstado(
                    requerimiento,
                    "Solo puedes anular requerimientos registrados u observados",
                    REGISTRADO, OBSERVADO
            );
        }

        cambiarEstado(
                requerimiento,
                ANULADO,
                usuario,
                observacionObligatoria(dto, "Debes indicar el motivo de la anulación")
        );

        return convertirARespuesta(
                requerimientoRepository.saveAndFlush(requerimiento)
        );
    }

    private void aplicarDatos(
            Requerimiento requerimiento,
            RequerimientoRegistroDTO dto) {

        TipoRequerimiento tipo = tipoRepository
                .findById(dto.getTipoRequerimientoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El tipo de requerimiento no existe"
                ));

        Prioridad prioridad = prioridadRepository
                .findById(dto.getPrioridadId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "La prioridad no existe"
                ));

        if (!Boolean.TRUE.equals(tipo.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de requerimiento está inactivo"
            );
        }

        if (!Boolean.TRUE.equals(prioridad.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La prioridad está inactiva"
            );
        }

        requerimiento.setTitulo(dto.getTitulo().trim());
        requerimiento.setDescripcion(dto.getDescripcion().trim());
        requerimiento.setTipo(tipo);
        requerimiento.setPrioridad(prioridad);
    }

    private void cambiarEstado(
            Requerimiento requerimiento,
            String nombreEstado,
            Usuario usuario,
            String observacion) {

        EstadoRequerimiento anterior = requerimiento.getEstado();
        EstadoRequerimiento nuevo = obtenerEstado(nombreEstado);

        requerimiento.setEstado(nuevo);

        if (Boolean.TRUE.equals(nuevo.getEstadoFinal())) {
            requerimiento.setFechaCierre(LocalDateTime.now());
        }

        registrarSeguimiento(requerimiento, anterior, nuevo, usuario, observacion);
    }

    private void registrarSeguimiento(
            Requerimiento requerimiento,
            EstadoRequerimiento anterior,
            EstadoRequerimiento nuevo,
            Usuario usuario,
            String observacion) {

        seguimientoRepository.save(SeguimientoRequerimiento.builder()
                .requerimiento(requerimiento)
                .estadoAnterior(anterior)
                .estadoNuevo(nuevo)
                .usuario(usuario)
                .observacion(observacion)
                .build());
    }

    private EstadoRequerimiento obtenerEstado(String nombre) {
        EstadoRequerimiento estado = estadoRepository
                .findByNombreIgnoreCase(nombre)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el estado " + nombre
                ));

        if (!Boolean.TRUE.equals(estado.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El estado " + nombre + " está inactivo"
            );
        }

        return estado;
    }

    private void validarConsulta(
            Requerimiento requerimiento,
            Usuario usuario,
            Authentication autenticacion) {

        boolean esPropio =
                tieneRol(autenticacion, "SOLICITANTE")
                        && esPropietario(requerimiento, usuario);

        if (!puedeVerTodos(autenticacion)
                && !esPropio
                && !esResponsableAsignado(requerimiento, usuario, autenticacion)) {

            throw new AccessDeniedException(
                    "No tienes permiso para consultar este requerimiento"
            );
        }
    }

    private void validarPropietarioOAdministrador(
            Requerimiento requerimiento,
            Usuario usuario,
            Authentication autenticacion,
            String mensaje) {

        boolean administrador =
                tieneRol(autenticacion, "ADMINISTRADOR");

        boolean solicitantePropietario =
                tieneRol(autenticacion, "SOLICITANTE")
                        && esPropietario(requerimiento, usuario);

        if (!administrador && !solicitantePropietario) {
            throw new AccessDeniedException(mensaje);
        }
    }

    private void validarResponsableOAdministrador(
            Requerimiento requerimiento,
            Usuario usuario,
            Authentication autenticacion) {

        if (!tieneRol(autenticacion, "ADMINISTRADOR")
                && !esResponsableAsignado(requerimiento, usuario, autenticacion)) {

            throw new AccessDeniedException(
                    "Solo el responsable asignado puede realizar esta acción"
            );
        }
    }

    private void validarResponsable(Usuario responsable) {
        boolean tieneRolResponsable = responsable.getRoles()
                .stream()
                .anyMatch(rol -> Boolean.TRUE.equals(rol.getActivo())
                        && "RESPONSABLE".equalsIgnoreCase(rol.getNombre().trim()));

        if (!Boolean.TRUE.equals(responsable.getActivo()) || !tieneRolResponsable) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El usuario seleccionado no es un responsable activo"
            );
        }

        if (responsable.getArea() == null
                || !Boolean.TRUE.equals(responsable.getArea().getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El responsable debe pertenecer a un área activa"
            );
        }
    }

    private void validarEstado(
            Requerimiento requerimiento,
            String mensaje,
            String... estados) {

        if (!estaEn(requerimiento, estados)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
        }
    }

    private boolean estaEn(Requerimiento requerimiento, String... estados) {
        String actual = normalizar(requerimiento.getEstado().getNombre());

        return Arrays.stream(estados)
                .map(this::normalizar)
                .anyMatch(actual::equals);
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }

    private String observacionOpcional(ObservacionDTO dto) {
        return dto == null ? null : observacionOpcional(dto.getObservacion());
    }

    private String observacionOpcional(String observacion) {
        return observacion == null || observacion.isBlank()
                ? null
                : observacion.trim();
    }

    private String observacionObligatoria(ObservacionDTO dto, String mensaje) {
        String observacion = observacionOpcional(dto);

        if (observacion == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }

        return observacion;
    }

    private Requerimiento obtenerRequerimiento(Long id) {
        return requerimientoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un requerimiento con ID " + id
                ));
    }

    private Usuario obtenerUsuario(Authentication autenticacion) {
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión"
            );
        }

        return usuarioRepository
                .findByCorreoIgnoreCase(autenticacion.getName())
                .filter(usuario -> Boolean.TRUE.equals(usuario.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "El usuario no está habilitado"
                ));
    }

    private boolean esPropietario(
            Requerimiento requerimiento,
            Usuario usuario) {

        return Objects.equals(
                requerimiento.getSolicitante().getId(),
                usuario.getId()
        );
    }

    private boolean esResponsableAsignado(
            Requerimiento requerimiento,
            Usuario usuario,
            Authentication autenticacion) {

        return tieneRol(autenticacion, "RESPONSABLE")
                && requerimiento.getResponsable() != null
                && Objects.equals(
                requerimiento.getResponsable().getId(),
                usuario.getId()
        );
    }

    private boolean tieneRol(
            Authentication autenticacion,
            String rol) {

        return autenticacion.getAuthorities()
                .stream()
                .anyMatch(permiso ->
                        permiso.getAuthority().equals("ROLE_" + rol));
    }

    private boolean puedeVerTodos(Authentication autenticacion) {
        return tieneRol(autenticacion, "ADMINISTRADOR")
                || tieneRol(autenticacion, "SUPERVISOR");
    }

    private String generarCodigo(Long id) {
        return "REQ-"
                + Year.now().getValue()
                + "-"
                + String.format("%06d", id);
    }

    private RequerimientoRespuestaDTO convertirARespuesta(
            Requerimiento requerimiento) {

        RequerimientoRespuestaDTO respuesta =
                RequerimientoRespuestaDTO.builder()
                        .id(requerimiento.getId())
                        .codigo(requerimiento.getCodigo())
                        .titulo(requerimiento.getTitulo())
                        .descripcion(requerimiento.getDescripcion())
                        .tipo(requerimiento.getTipo().getNombre())
                        .prioridad(requerimiento.getPrioridad().getNombre())
                        .estado(requerimiento.getEstado().getNombre())
                        .areaSolicitanteId(
                                requerimiento.getAreaSolicitante().getId()
                        )
                        .areaSolicitante(
                                requerimiento.getAreaSolicitante().getNombre()
                        )
                        .solicitanteId(requerimiento.getSolicitante().getId())
                        .solicitante(
                                nombreCompleto(requerimiento.getSolicitante())
                        )
                        .fechaRegistro(requerimiento.getFechaRegistro())
                        .fechaActualizacion(
                                requerimiento.getFechaActualizacion()
                        )
                        .fechaLimiteAtencion(
                                requerimiento.getFechaLimiteAtencion()
                        )
                        .fechaCierre(requerimiento.getFechaCierre())
                        .build();

        if (requerimiento.getAreaResponsable() != null) {
            respuesta.setAreaResponsableId(
                    requerimiento.getAreaResponsable().getId()
            );
            respuesta.setAreaResponsable(
                    requerimiento.getAreaResponsable().getNombre()
            );
        }

        if (requerimiento.getResponsable() != null) {
            respuesta.setResponsableId(
                    requerimiento.getResponsable().getId()
            );
            respuesta.setResponsable(
                    nombreCompleto(requerimiento.getResponsable())
            );
        }

        return respuesta;
    }

    private SeguimientoRespuestaDTO convertirSeguimiento(
            SeguimientoRequerimiento seguimiento) {

        return SeguimientoRespuestaDTO.builder()
                .id(seguimiento.getId())
                .estadoAnterior(seguimiento.getEstadoAnterior() != null
                        ? seguimiento.getEstadoAnterior().getNombre()
                        : null)
                .estadoNuevo(seguimiento.getEstadoNuevo().getNombre())
                .usuario(nombreCompleto(seguimiento.getUsuario()))
                .observacion(seguimiento.getObservacion())
                .fecha(seguimiento.getFecha())
                .build();
    }

    private String nombreCompleto(Usuario usuario) {
        return usuario.getNombres() + " " + usuario.getApellidos();
    }
}