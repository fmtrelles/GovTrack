package com.GovTrack.app.config;

import com.GovTrack.app.model.Area;
import com.GovTrack.app.model.EstadoRequerimiento;
import com.GovTrack.app.model.Prioridad;
import com.GovTrack.app.model.Rol;
import com.GovTrack.app.model.TipoRequerimiento;
import com.GovTrack.app.model.Usuario;
import com.GovTrack.app.repository.AreaRepository;
import com.GovTrack.app.repository.EstadoRequerimientoRepository;
import com.GovTrack.app.repository.PrioridadRepository;
import com.GovTrack.app.repository.RolRepository;
import com.GovTrack.app.repository.TipoRequerimientoRepository;
import com.GovTrack.app.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DatosIniciales.class);

    private final RolRepository rolRepository;
    private final EstadoRequerimientoRepository estadoRepository;
    private final PrioridadRepository prioridadRepository;
    private final TipoRequerimientoRepository tipoRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String correoAdministrador;
    private final String passwordAdministrador;

    public DatosIniciales(
            RolRepository rolRepository,
            EstadoRequerimientoRepository estadoRepository,
            PrioridadRepository prioridadRepository,
            TipoRequerimientoRepository tipoRepository,
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${govtrack.admin.correo}") String correoAdministrador,
            @Value("${govtrack.admin.password:}") String passwordAdministrador) {

        this.rolRepository = rolRepository;
        this.estadoRepository = estadoRepository;
        this.prioridadRepository = prioridadRepository;
        this.tipoRepository = tipoRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.correoAdministrador = correoAdministrador;
        this.passwordAdministrador = passwordAdministrador;
    }

    @Override
    @Transactional
    public void run(String... args) {
        registrarRoles();
        registrarEstados();
        registrarPrioridades();
        registrarTipos();
        registrarAreas();
        registrarAdministrador();
    }

    private void registrarRoles() {
        registrarRol("SOLICITANTE", "Registra y consulta requerimientos");
        registrarRol("RESPONSABLE", "Atiende los requerimientos asignados");
        registrarRol("SUPERVISOR", "Revisa, aprueba y deriva los requerimientos");
        registrarRol("ADMINISTRADOR", "Administra y supervisa el sistema");
    }

    private void registrarRol(String nombre, String descripcion) {
        if (rolRepository.existsByNombreIgnoreCase(nombre)) {
            return;
        }

        rolRepository.save(Rol.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .build());
    }

    private void registrarEstados() {
        registrarEstado("REGISTRADO", "Requerimiento registrado", 1, false);
        registrarEstado("DERIVADO", "Requerimiento derivado a un área responsable", 2, false);
        registrarEstado("EN REVISIÓN", "Requerimiento en proceso de revisión", 3, false);
        registrarEstado("OBSERVADO", "Requerimiento devuelto con observaciones", 4, false);
        registrarEstado("EN ATENCIÓN", "Requerimiento actualmente en atención", 5, false);
        registrarEstado("ATENDIDO", "Requerimiento atendido", 6, false);
        registrarEstado("CERRADO", "Requerimiento finalizado y cerrado", 7, true);
        registrarEstado("ANULADO", "Requerimiento anulado", 8, true);
    }

    private void registrarEstado(
            String nombre,
            String descripcion,
            int orden,
            boolean estadoFinal) {

        if (estadoRepository.existsByNombreIgnoreCase(nombre)) {
            return;
        }

        int ordenDisponible = estadoRepository.existsByOrden(orden)
                ? estadoRepository.findTopByOrderByOrdenDesc()
                .map(estado -> estado.getOrden() + 1)
                .orElse(orden)
                : orden;

        estadoRepository.save(EstadoRequerimiento.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .orden(ordenDisponible)
                .estadoFinal(estadoFinal)
                .build());
    }

    private void registrarPrioridades() {
        registrarPrioridad("BAJA", "Atención de prioridad baja", 1);
        registrarPrioridad("MEDIA", "Atención de prioridad media", 2);
        registrarPrioridad("ALTA", "Atención de prioridad alta", 3);
        registrarPrioridad("URGENTE", "Requiere atención inmediata", 4);
    }

    private void registrarPrioridad(
            String nombre,
            String descripcion,
            int nivel) {

        if (prioridadRepository.existsByNombreIgnoreCase(nombre)) {
            return;
        }

        int nivelDisponible = prioridadRepository.existsByNivel(nivel)
                ? prioridadRepository.findTopByOrderByNivelDesc()
                .map(prioridad -> prioridad.getNivel() + 1)
                .orElse(nivel)
                : nivel;

        prioridadRepository.save(Prioridad.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .nivel(nivelDisponible)
                .build());
    }

    private void registrarTipos() {
        registrarTipo("BIEN", "Adquisición de bienes o materiales");
        registrarTipo("SERVICIO", "Contratación de servicios");
        registrarTipo("MANTENIMIENTO", "Mantenimiento de equipos o instalaciones");
        registrarTipo("SERVICIO ESPECIALIZADO", "Contratación de un servicio especializado");
    }

    private void registrarTipo(String nombre, String descripcion) {
        if (tipoRepository.existsByNombreIgnoreCase(nombre)) {
            return;
        }

        tipoRepository.save(TipoRequerimiento.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .build());
    }

    private void registrarAreas() {
        registrarArea("Oficina de Contabilidad", "CONT");
        registrarArea("Oficina de Logística", "LOG");
        registrarArea("Oficina de Tecnologías de la Información", "TI");
    }

    private void registrarArea(String nombre, String siglas) {
        if (areaRepository.existsBySiglasIgnoreCase(siglas)
                || areaRepository.findByNombreIgnoreCase(nombre).isPresent()) {
            return;
        }

        areaRepository.save(Area.builder()
                .nombre(nombre)
                .siglas(siglas)
                .build());
    }

    private void registrarAdministrador() {
        if (usuarioRepository.existsByActivoTrueAndRoles_NombreIgnoreCase(
                "ADMINISTRADOR")) {
            return;
        }

        if (passwordAdministrador == null || passwordAdministrador.isBlank()) {
            log.warn("No existe un administrador activo. Configura ADMIN_PASSWORD para crearlo al iniciar");
            return;
        }

        String correo = correoAdministrador.trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            log.warn("El correo {} ya está registrado y no tiene el rol ADMINISTRADOR", correo);
            return;
        }

        Rol rol = rolRepository.findByNombreIgnoreCase("ADMINISTRADOR")
                .orElseThrow();

        Area area = areaRepository.findBySiglasIgnoreCase("TI")
                .or(() -> areaRepository.findByActivoTrueOrderByNombreAsc()
                        .stream()
                        .findFirst())
                .orElseThrow();

        usuarioRepository.save(Usuario.builder()
                .nombres("Administrador")
                .apellidos("del Sistema")
                .correo(correo)
                .password(passwordEncoder.encode(passwordAdministrador))
                .activo(true)
                .area(area)
                .roles(new HashSet<>(Set.of(rol)))
                .build());

        log.info("Se creó el usuario administrador {}", correo);
    }
}