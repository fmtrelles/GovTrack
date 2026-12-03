package com.GovTrack.app.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FlujoRequerimientoTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void debeCompletarElFlujoDeAprobacionYAtencion() throws Exception {
        String admin = iniciarSesion("admin@govtrack.pe", "Admin12345");

        Long areaId = numero(
                mockMvc.perform(get("/api/areas/activas"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                "$[0].id"
        );

        String roles = mockMvc.perform(conToken(get("/api/usuarios/roles"), admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long rolSupervisor = numero(roles, "$[?(@.nombre == 'SUPERVISOR')].id");
        Long rolResponsable = numero(roles, "$[?(@.nombre == 'RESPONSABLE')].id");

        registrarUsuario(admin, "supervisor.flujo@govtrack.pe", areaId, rolSupervisor);

        Long responsableId = registrarUsuario(
                admin,
                "responsable.flujo@govtrack.pe",
                areaId,
                rolResponsable
        );

        String solicitante = extraerToken(mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Ana",
                                  "apellidos": "Torres",
                                  "correo": "solicitante.flujo@govtrack.pe",
                                  "password": "Clave12345",
                                  "areaId": %d
                                }
                                """.formatted(areaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles", hasItem("SOLICITANTE")))
                .andReturn().getResponse().getContentAsString());

        String catalogos = mockMvc.perform(conToken(get("/api/catalogos"), solicitante))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long requerimientoId = numero(
                mockMvc.perform(conToken(post("/api/requerimientos"), solicitante)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "titulo": "Compra de monitores",
                                          "descripcion": "Se requieren tres monitores para el área",
                                          "tipoRequerimientoId": %d,
                                          "prioridadId": %d
                                        }
                                        """.formatted(
                                        numero(catalogos, "$.tipos[0].id"),
                                        numero(catalogos, "$.prioridades[0].id")
                                )))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.estado").value("REGISTRADO"))
                        .andReturn().getResponse().getContentAsString(),
                "$.id"
        );

        String ruta = "/api/requerimientos/" + requerimientoId;
        String supervisor = iniciarSesion("supervisor.flujo@govtrack.pe", "Clave12345");

        mockMvc.perform(conToken(patch(ruta + "/aprobar"), supervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "responsableId": %d,
                                  "fechaLimiteAtencion": "%s"
                                }
                                """.formatted(responsableId, LocalDate.now().plusDays(7))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DERIVADO"))
                .andExpect(jsonPath("$.responsableId").value(responsableId));

        String responsable = iniciarSesion("responsable.flujo@govtrack.pe", "Clave12345");

        mockMvc.perform(conToken(patch(ruta + "/revisar"), responsable))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN REVISIÓN"));

        mockMvc.perform(conToken(patch(ruta + "/iniciar-atencion"), responsable))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN ATENCIÓN"));

        mockMvc.perform(conToken(patch(ruta + "/finalizar-atencion"), responsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observacion\": \"Monitores entregados\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ATENDIDO"));

        mockMvc.perform(conToken(patch(ruta + "/cerrar"), solicitante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADO"))
                .andExpect(jsonPath("$.fechaCierre").exists());

        mockMvc.perform(conToken(get(ruta + "/seguimientos"), solicitante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void debeResponderErroresConUnFormatoUniforme() throws Exception {
        String admin = iniciarSesion("admin@govtrack.pe", "Admin12345");

        mockMvc.perform(conToken(get("/api/requerimientos/999999"), admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(conToken(post("/api/areas"), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"\", \"siglas\": \"\", \"activo\": true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.siglas").exists());

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void debeImpedirQueUnSolicitanteAdministreUsuarios() throws Exception {
        Long areaId = numero(
                mockMvc.perform(get("/api/areas/activas"))
                        .andReturn().getResponse().getContentAsString(),
                "$[0].id"
        );

        String solicitante = extraerToken(mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Luis",
                                  "apellidos": "Ramos",
                                  "correo": "solicitante.permisos@govtrack.pe",
                                  "password": "Clave12345",
                                  "areaId": %d
                                }
                                """.formatted(areaId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        mockMvc.perform(conToken(get("/api/usuarios"), solicitante))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    private Long registrarUsuario(
            String token,
            String correo,
            Long areaId,
            Long rolId) throws Exception {

        String respuesta = mockMvc.perform(conToken(post("/api/usuarios"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Usuario",
                                  "apellidos": "Flujo",
                                  "correo": "%s",
                                  "password": "Clave12345",
                                  "areaId": %d,
                                  "rolIds": [%d],
                                  "activo": true
                                }
                                """.formatted(correo, areaId, rolId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return numero(respuesta, "$.id");
    }

    private String iniciarSesion(String correo, String password) throws Exception {
        return extraerToken(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "correo": "%s",
                                  "password": "%s"
                                }
                                """.formatted(correo, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private MockHttpServletRequestBuilder conToken(
            MockHttpServletRequestBuilder solicitud,
            String token) {

        return solicitud.header("Authorization", "Bearer " + token);
    }

    private String extraerToken(String respuesta) {
        return JsonPath.read(respuesta, "$.token");
    }

    private Long numero(String json, String ruta) {
        Object valor = JsonPath.read(json, ruta);

        if (valor instanceof List<?> lista) {
            valor = lista.get(0);
        }

        return ((Number) valor).longValue();
    }
}