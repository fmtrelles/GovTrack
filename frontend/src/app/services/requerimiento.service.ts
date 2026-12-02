import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { UsuarioSesion } from './auth.service';

export interface Opcion {
  id: number;
  nombre: string;
}

export interface Catalogos {
  tipos: Opcion[];
  prioridades: Opcion[];
  estados: Opcion[];
}

export interface RequerimientoSolicitud {
  titulo: string;
  descripcion: string;
  tipoRequerimientoId: number;
  prioridadId: number;
}

export interface AprobacionSolicitud {
  responsableId: number;
  fechaLimiteAtencion: string;
  observacion: string;
}

export interface Requerimiento {
  id: number;
  codigo: string;
  titulo: string;
  descripcion: string;
  tipo: string;
  prioridad: string;
  estado: string;
  areaSolicitanteId: number;
  areaSolicitante: string;
  solicitanteId: number;
  solicitante: string;
  areaResponsableId: number | null;
  areaResponsable: string | null;
  responsableId: number | null;
  responsable: string | null;
  fechaRegistro: string;
  fechaActualizacion: string | null;
  fechaLimiteAtencion: string | null;
  fechaCierre: string | null;
}

export interface Seguimiento {
  id: number;
  estadoAnterior: string | null;
  estadoNuevo: string;
  usuario: string;
  observacion: string | null;
  fecha: string;
}

export type AccionRequerimiento =
  | 'revisar'
  | 'observar'
  | 'iniciar-atencion'
  | 'finalizar-atencion'
  | 'cerrar'
  | 'anular';

export interface AccionDisponible {
  accion: AccionRequerimiento;
  etiqueta: string;
  observacionObligatoria: boolean;
  confirmacion: string | null;
  peligro: boolean;
}

export function normalizarEstado(estado: string): string {
  return estado
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .trim()
    .toUpperCase();
}

export function claseEstado(estado: string): string {
  return 'estado estado-' + normalizarEstado(estado)
    .toLowerCase()
    .replace(/\s+/g, '-');
}

@Injectable({
  providedIn: 'root'
})
export class RequerimientoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/requerimientos`;

  listar(estadoId: string = '') {
    let params = new HttpParams();

    if (estadoId) {
      params = params.set('estadoId', estadoId);
    }

    return this.http.get<Requerimiento[]>(this.url, { params });
  }

  obtenerCatalogos() {
    return this.http.get<Catalogos>(`${environment.apiUrl}/api/catalogos`);
  }

  listarResponsables() {
    return this.http.get<Opcion[]>(
      `${environment.apiUrl}/api/usuarios/responsables`
    );
  }

  buscarPorId(id: number) {
    return this.http.get<Requerimiento>(`${this.url}/${id}`);
  }

  listarSeguimientos(id: number) {
    return this.http.get<Seguimiento[]>(`${this.url}/${id}/seguimientos`);
  }

  registrar(datos: RequerimientoSolicitud) {
    return this.http.post<Requerimiento>(this.url, datos);
  }

  actualizar(id: number, datos: RequerimientoSolicitud) {
    return this.http.put<Requerimiento>(`${this.url}/${id}`, datos);
  }

  eliminar(id: number) {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  aprobar(id: number, datos: AprobacionSolicitud) {
    return this.http.patch<Requerimiento>(`${this.url}/${id}/aprobar`, datos);
  }

  ejecutarAccion(
    id: number,
    accion: AccionRequerimiento,
    observacion: string
  ) {
    return this.http.patch<Requerimiento>(
      `${this.url}/${id}/${accion}`,
      { observacion }
    );
  }

  puedeCrear(usuario: UsuarioSesion | null): boolean {
    return this.tieneRol(usuario, 'SOLICITANTE', 'ADMINISTRADOR');
  }

  puedeModificar(
    usuario: UsuarioSesion | null,
    requerimiento: Requerimiento
  ): boolean {
    return this.esPropietarioOAdministrador(usuario, requerimiento)
      && this.estaEn(requerimiento, 'REGISTRADO', 'OBSERVADO');
  }

  puedeEliminar(
    usuario: UsuarioSesion | null,
    requerimiento: Requerimiento
  ): boolean {
    return this.esPropietarioOAdministrador(usuario, requerimiento)
      && this.estaEn(requerimiento, 'REGISTRADO');
  }

  puedeAprobar(
    usuario: UsuarioSesion | null,
    requerimiento: Requerimiento
  ): boolean {
    if (!usuario || !this.estaEn(requerimiento, 'REGISTRADO')) {
      return false;
    }

    return this.tieneRol(usuario, 'ADMINISTRADOR')
      || (
        this.tieneRol(usuario, 'SUPERVISOR')
        && usuario.usuarioId !== requerimiento.solicitanteId
      );
  }

  accionesDisponibles(
    usuario: UsuarioSesion | null,
    requerimiento: Requerimiento
  ): AccionDisponible[] {
    if (!usuario) {
      return [];
    }

    const acciones: AccionDisponible[] = [];

    const administrador = this.tieneRol(usuario, 'ADMINISTRADOR');
    const supervisa = administrador || this.tieneRol(usuario, 'SUPERVISOR');

    const responsable = administrador || (
      this.tieneRol(usuario, 'RESPONSABLE')
      && usuario.usuarioId === requerimiento.responsableId
    );

    const propietario = this.tieneRol(usuario, 'SOLICITANTE')
      && usuario.usuarioId === requerimiento.solicitanteId;

    if (responsable && this.estaEn(requerimiento, 'DERIVADO')) {
      acciones.push(this.accion('revisar', 'Recibir para revisión', false));
    }

    if (responsable && this.estaEn(requerimiento, 'EN REVISIÓN')) {
      acciones.push(this.accion('iniciar-atencion', 'Iniciar atención', false));
      acciones.push(this.accion('observar', 'Observar', true));
    }

    if (responsable && this.estaEn(requerimiento, 'EN ATENCIÓN')) {
      acciones.push(this.accion('finalizar-atencion', 'Registrar atención', true));
    }

    if ((supervisa || propietario) && this.estaEn(requerimiento, 'ATENDIDO')) {
      acciones.push(this.accion('cerrar', 'Dar conformidad y cerrar', false));
    }

    const anulablePorSupervision = supervisa && this.estaEn(
      requerimiento,
      'REGISTRADO',
      'DERIVADO',
      'EN REVISIÓN',
      'OBSERVADO',
      'EN ATENCIÓN'
    );

    const anulablePorSolicitante = propietario
      && this.estaEn(requerimiento, 'OBSERVADO');

    if (anulablePorSupervision || anulablePorSolicitante) {
      acciones.push({
        ...this.accion('anular', 'Anular', true),
        confirmacion: `¿Deseas anular el requerimiento ${requerimiento.codigo}? Esta acción no se puede deshacer.`,
        peligro: true
      });
    }

    return acciones;
  }

  estaEn(requerimiento: Requerimiento, ...estados: string[]): boolean {
    const actual = normalizarEstado(requerimiento.estado);

    return estados.some(estado => normalizarEstado(estado) === actual);
  }

  private accion(
    accion: AccionRequerimiento,
    etiqueta: string,
    observacionObligatoria: boolean
  ): AccionDisponible {
    return {
      accion,
      etiqueta,
      observacionObligatoria,
      confirmacion: null,
      peligro: false
    };
  }

  private esPropietarioOAdministrador(
    usuario: UsuarioSesion | null,
    requerimiento: Requerimiento
  ): boolean {
    return this.tieneRol(usuario, 'ADMINISTRADOR')
      || (
        this.tieneRol(usuario, 'SOLICITANTE')
        && usuario?.usuarioId === requerimiento.solicitanteId
      );
  }

  private tieneRol(
    usuario: UsuarioSesion | null,
    ...roles: string[]
  ): boolean {
    return usuario?.roles.some(rol => roles.includes(rol)) ?? false;
  }
}
