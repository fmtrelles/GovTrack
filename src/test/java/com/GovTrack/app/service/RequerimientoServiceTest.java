package com.GovTrack.app.service;

import com.GovTrack.app.dto.AprobacionDTO;
import com.GovTrack.app.dto.ObservacionDTO;
import com.GovTrack.app.dto.RequerimientoRegistroDTO;
import com.GovTrack.app.dto.RequerimientoRespuestaDTO;
import com.GovTrack.app.model.Area;
import com.GovTrack.app.model.EstadoRequerimiento;
import com.GovTrack.app.model.Prioridad;
import com.GovTrack.app.model.Requerimiento;
import com.GovTrack.app.model.Rol;
import com.GovTrack.app.model.SeguimientoRequerimiento;
import com.GovTrack.app.model.TipoRequerimiento;
import com.GovTrack.app.model.Usuario;
import com.GovTrack.app.repository.EstadoRequerimientoRepository;
import com.GovTrack.app.repository.PrioridadRepository;
import com.GovTrack.app.repository.RequerimientoRepository;
import com.GovTrack.app.repository.SeguimientoRequerimientoRepository;
import com.GovTrack.app.repository.TipoRequerimientoRepository;
import com.GovTrack.app.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Year;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequerimientoServiceTest {

    @Mock
    private RequerimientoRepository requerimientoRepository;

    @Mock
    private TipoRequerimientoRepository tipoRepository;

    @Mock
    private PrioridadRepository prioridadRepository;

    @Mock
    private EstadoRequerimientoRepository estadoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SeguimientoRequerimientoRepository seguimientoRepository;

    @InjectMocks
    private RequerimientoService requerimientoService;

    @Test
    void debeRegistrarUnRequerimientoConEstadoRegistrado() {
        Area area = Area.builder()
                .id(1L)
                .nombre("Contabilidad")
                .siglas("CONT")
                .activo(true)
                .build();

        Usuario solicitante = Usuario.builder()
                .id(2L)
                .nombres("Usuario")
                .apellidos("Prueba")
                .correo("prueba@govtrack.pe")
                .activo(true)
                .area(area)
                .build();

        TipoRequerimiento tipo = TipoRequerimiento.builder()
                .id(1L)
                .nombre("BIEN")
                .activo(true)
                .build();

        Prioridad prioridad = Prioridad.builder()
                .id(3L)
                .nombre("ALTA")
                .nivel(3)
                .activo(true)
                .build();

        EstadoRequerimiento estado = EstadoRequerimiento.builder()
                .id(1L)
                .nombre("REGISTRADO")
                .orden(1)
                .activo(true)
                .build();

        Authentication autenticacion =
                new UsernamePasswordAuthenticationToken(
                        "prueba@govtrack.pe",
                        null,
                        List.of(
                                new SimpleGrantedAuthority("ROLE_SOLICITANTE")
                        )
                );

        RequerimientoRegistroDTO dto = new RequerimientoRegistroDTO();

        dto.setTitulo("Compra de computadoras");
        dto.setDescripcion(
                "Se solicita la adquisición de cinco computadoras"
        );
        dto.setTipoRequerimientoId(1L);
        dto.setPrioridadId(3L);

        when(usuarioRepository.findByCorreoIgnoreCase("prueba@govtrack.pe"))
                .thenReturn(Optional.of(solicitante));

        when(tipoRepository.findById(1L))
                .thenReturn(Optional.of(tipo));

        when(prioridadRepository.findById(3L))
                .thenReturn(Optional.of(prioridad));

        when(estadoRepository.findByNombreIgnoreCase("REGISTRADO"))
                .thenReturn(Optional.of(estado));

        when(requerimientoRepository.saveAndFlush(any(Requerimiento.class)))
                .thenAnswer(invocacion -> {
                    Requerimiento requerimiento = invocacion.getArgument(0);

                    assertNotNull(requerimiento.getCodigo());
                    assertFalse(requerimiento.getCodigo().isBlank());

                    if (requerimiento.getId() == null) {
                        requerimiento.setId(1L);
                    }

                    return requerimiento;
                });

        String codigoEsperado =
                "REQ-" + Year.now().getValue() + "-000001";

        RequerimientoRespuestaDTO resultado =
                requerimientoService.registrar(dto, autenticacion);

        assertEquals(1L, resultado.getId());
        assertEquals(codigoEsperado, resultado.getCodigo());
        assertEquals("Compra de computadoras", resultado.getTitulo());
        assertEquals("REGISTRADO", resultado.getEstado());
        assertEquals("BIEN", resultado.getTipo());
        assertEquals("ALTA", resultado.getPrioridad());
        assertEquals(1L, resultado.getAreaSolicitanteId());
        assertEquals("Contabilidad", resultado.getAreaSolicitante());
        assertEquals(2L, resultado.getSolicitanteId());
        assertEquals("Usuario Prueba", resultado.getSolicitante());

        verify(usuarioRepository)
                .findByCorreoIgnoreCase("prueba@govtrack.pe");

        verify(requerimientoRepository, times(2))
                .saveAndFlush(any(Requerimiento.class));

        verify(seguimientoRepository)
                .save(any(SeguimientoRequerimiento.class));
    }

    @Test
    void debeAprobarYDerivarUnRequerimientoRegistrado() {
        Usuario supervisor = crearUsuario(7L, "supervisor@govtrack.pe");
        Usuario responsable = crearUsuario(5L, "responsable@govtrack.pe");

        responsable.setRoles(new HashSet<>(Set.of(
                Rol.builder().id(2L).nombre("RESPONSABLE").activo(true).build()
        )));

        Requerimiento requerimiento = crearRequerimiento("REGISTRADO");

        EstadoRequerimiento derivado = EstadoRequerimiento.builder()
                .id(2L)
                .nombre("DERIVADO")
                .orden(2)
                .activo(true)
                .build();

        AprobacionDTO dto = new AprobacionDTO();
        LocalDate fechaLimite = LocalDate.now().plusDays(5);

        dto.setResponsableId(5L);
        dto.setFechaLimiteAtencion(fechaLimite);

        when(usuarioRepository.findByCorreoIgnoreCase("supervisor@govtrack.pe"))
                .thenReturn(Optional.of(supervisor));

        when(requerimientoRepository.findById(10L))
                .thenReturn(Optional.of(requerimiento));

        when(usuarioRepository.findById(5L))
                .thenReturn(Optional.of(responsable));

        when(estadoRepository.findByNombreIgnoreCase("DERIVADO"))
                .thenReturn(Optional.of(derivado));

        when(requerimientoRepository.saveAndFlush(any(Requerimiento.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        RequerimientoRespuestaDTO resultado = requerimientoService.aprobar(
                10L,
                dto,
                crearAutenticacion("supervisor@govtrack.pe", "ROLE_SUPERVISOR")
        );

        assertEquals("DERIVADO", resultado.getEstado());
        assertEquals(5L, resultado.getResponsableId());
        assertEquals("Contabilidad", resultado.getAreaResponsable());
        assertEquals(
                fechaLimite.atTime(23, 59, 59),
                resultado.getFechaLimiteAtencion()
        );

        verify(seguimientoRepository)
                .save(any(SeguimientoRequerimiento.class));
    }

    @Test
    void debeRechazarLaAprobacionDeUnRequerimientoQueNoEstaRegistrado() {
        Usuario supervisor = crearUsuario(7L, "supervisor@govtrack.pe");
        Requerimiento requerimiento = crearRequerimiento("DERIVADO");

        AprobacionDTO dto = new AprobacionDTO();

        dto.setResponsableId(5L);
        dto.setFechaLimiteAtencion(LocalDate.now());

        when(usuarioRepository.findByCorreoIgnoreCase("supervisor@govtrack.pe"))
                .thenReturn(Optional.of(supervisor));

        when(requerimientoRepository.findById(10L))
                .thenReturn(Optional.of(requerimiento));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> requerimientoService.aprobar(
                        10L,
                        dto,
                        crearAutenticacion("supervisor@govtrack.pe", "ROLE_SUPERVISOR")
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(seguimientoRepository, never())
                .save(any(SeguimientoRequerimiento.class));
    }

    @Test
    void debeImpedirQueUnSolicitanteModifiqueUnRequerimientoAjeno() {
        Usuario otroSolicitante = crearUsuario(9L, "otro@govtrack.pe");
        Requerimiento requerimiento = crearRequerimiento("REGISTRADO");

        when(usuarioRepository.findByCorreoIgnoreCase("otro@govtrack.pe"))
                .thenReturn(Optional.of(otroSolicitante));

        when(requerimientoRepository.findById(10L))
                .thenReturn(Optional.of(requerimiento));

        assertThrows(
                AccessDeniedException.class,
                () -> requerimientoService.actualizar(
                        10L,
                        crearDatosValidos(),
                        crearAutenticacion("otro@govtrack.pe", "ROLE_SOLICITANTE")
                )
        );
    }

    @Test
    void debeVolverARegistradoAlSubsanarUnRequerimientoObservado() {
        Requerimiento requerimiento = crearRequerimiento("OBSERVADO");
        Usuario solicitante = requerimiento.getSolicitante();

        EstadoRequerimiento registrado = EstadoRequerimiento.builder()
                .id(1L)
                .nombre("REGISTRADO")
                .orden(1)
                .activo(true)
                .build();

        when(usuarioRepository.findByCorreoIgnoreCase("prueba@govtrack.pe"))
                .thenReturn(Optional.of(solicitante));

        when(requerimientoRepository.findById(10L))
                .thenReturn(Optional.of(requerimiento));

        when(tipoRepository.findById(1L))
                .thenReturn(Optional.of(requerimiento.getTipo()));

        when(prioridadRepository.findById(3L))
                .thenReturn(Optional.of(requerimiento.getPrioridad()));

        when(estadoRepository.findByNombreIgnoreCase("REGISTRADO"))
                .thenReturn(Optional.of(registrado));

        when(requerimientoRepository.saveAndFlush(any(Requerimiento.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        RequerimientoRespuestaDTO resultado = requerimientoService.actualizar(
                10L,
                crearDatosValidos(),
                crearAutenticacion("prueba@govtrack.pe", "ROLE_SOLICITANTE")
        );

        assertEquals("REGISTRADO", resultado.getEstado());
        assertEquals("Compra de impresoras", resultado.getTitulo());

        verify(seguimientoRepository)
                .save(any(SeguimientoRequerimiento.class));
    }

    @Test
    void debeExigirUnaObservacionAlObservarUnRequerimiento() {
        Usuario supervisor = crearUsuario(7L, "supervisor@govtrack.pe");
        Requerimiento requerimiento = crearRequerimiento("REGISTRADO");

        when(usuarioRepository.findByCorreoIgnoreCase("supervisor@govtrack.pe"))
                .thenReturn(Optional.of(supervisor));

        when(requerimientoRepository.findById(10L))
                .thenReturn(Optional.of(requerimiento));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> requerimientoService.observar(
                        10L,
                        new ObservacionDTO(),
                        crearAutenticacion("supervisor@govtrack.pe", "ROLE_SUPERVISOR")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    private Authentication crearAutenticacion(String correo, String rol) {
        return new UsernamePasswordAuthenticationToken(
                correo,
                null,
                List.of(new SimpleGrantedAuthority(rol))
        );
    }

    private Usuario crearUsuario(Long id, String correo) {
        Area area = Area.builder()
                .id(1L)
                .nombre("Contabilidad")
                .siglas("CONT")
                .activo(true)
                .build();

        return Usuario.builder()
                .id(id)
                .nombres("Usuario")
                .apellidos("Prueba")
                .correo(correo)
                .activo(true)
                .area(area)
                .build();
    }

    private Requerimiento crearRequerimiento(String estado) {
        Usuario solicitante = crearUsuario(2L, "prueba@govtrack.pe");

        return Requerimiento.builder()
                .id(10L)
                .codigo("REQ-2026-000010")
                .titulo("Compra de computadoras")
                .descripcion("Se solicita la adquisición de cinco computadoras")
                .tipo(TipoRequerimiento.builder()
                        .id(1L)
                        .nombre("BIEN")
                        .activo(true)
                        .build())
                .prioridad(Prioridad.builder()
                        .id(3L)
                        .nombre("ALTA")
                        .nivel(3)
                        .activo(true)
                        .build())
                .estado(EstadoRequerimiento.builder()
                        .id(1L)
                        .nombre(estado)
                        .orden(1)
                        .activo(true)
                        .build())
                .areaSolicitante(solicitante.getArea())
                .solicitante(solicitante)
                .build();
    }

    private RequerimientoRegistroDTO crearDatosValidos() {
        RequerimientoRegistroDTO dto = new RequerimientoRegistroDTO();

        dto.setTitulo("Compra de impresoras");
        dto.setDescripcion("Se solicita la adquisición de dos impresoras");
        dto.setTipoRequerimientoId(1L);
        dto.setPrioridadId(3L);

        return dto;
    }
}