import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface Area {
  id: number;
  nombre: string;
  siglas: string;
  activo: boolean;
}

export interface AreaSolicitud {
  nombre: string;
  siglas: string;
  activo: boolean;
}

export interface TipoRequerimiento {
  id: number;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
}

export interface TipoSolicitud {
  nombre: string;
  descripcion: string;
  activo: boolean;
}

export interface Prioridad {
  id: number;
  nombre: string;
  nivel: number;
  descripcion: string | null;
  activo: boolean;
}

export interface PrioridadSolicitud {
  nombre: string;
  nivel: number;
  descripcion: string;
  activo: boolean;
}

export interface Rol {
  id: number;
  nombre: string;
  descripcion: string | null;
}

export interface Usuario {
  id: number;
  nombres: string;
  apellidos: string;
  correo: string;
  activo: boolean;
  areaId: number;
  area: string;
  rolIds: number[];
  roles: string[];
}

export interface UsuarioSolicitud {
  nombres: string;
  apellidos: string;
  correo: string;
  password: string | null;
  areaId: number;
  rolIds: number[];
  activo: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class AdministracionService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/api`;

  listarAreas() {
    return this.http.get<Area[]>(`${this.api}/areas`);
  }

  listarAreasActivas() {
    return this.http.get<Area[]>(`${this.api}/areas/activas`);
  }

  registrarArea(datos: AreaSolicitud) {
    return this.http.post<Area>(`${this.api}/areas`, datos);
  }

  actualizarArea(id: number, datos: AreaSolicitud) {
    return this.http.put<Area>(`${this.api}/areas/${id}`, datos);
  }

  eliminarArea(id: number) {
    return this.http.delete<void>(`${this.api}/areas/${id}`);
  }

  listarTipos() {
    return this.http.get<TipoRequerimiento[]>(`${this.api}/tipos-requerimiento`);
  }

  registrarTipo(datos: TipoSolicitud) {
    return this.http.post<TipoRequerimiento>(`${this.api}/tipos-requerimiento`, datos);
  }

  actualizarTipo(id: number, datos: TipoSolicitud) {
    return this.http.put<TipoRequerimiento>(`${this.api}/tipos-requerimiento/${id}`, datos);
  }

  eliminarTipo(id: number) {
    return this.http.delete<void>(`${this.api}/tipos-requerimiento/${id}`);
  }

  listarPrioridades() {
    return this.http.get<Prioridad[]>(`${this.api}/prioridades`);
  }

  registrarPrioridad(datos: PrioridadSolicitud) {
    return this.http.post<Prioridad>(`${this.api}/prioridades`, datos);
  }

  actualizarPrioridad(id: number, datos: PrioridadSolicitud) {
    return this.http.put<Prioridad>(`${this.api}/prioridades/${id}`, datos);
  }

  eliminarPrioridad(id: number) {
    return this.http.delete<void>(`${this.api}/prioridades/${id}`);
  }

  listarUsuarios() {
    return this.http.get<Usuario[]>(`${this.api}/usuarios`);
  }

  buscarUsuario(id: number) {
    return this.http.get<Usuario>(`${this.api}/usuarios/${id}`);
  }

  listarRoles() {
    return this.http.get<Rol[]>(`${this.api}/usuarios/roles`);
  }

  registrarUsuario(datos: UsuarioSolicitud) {
    return this.http.post<Usuario>(`${this.api}/usuarios`, datos);
  }

  actualizarUsuario(id: number, datos: UsuarioSolicitud) {
    return this.http.put<Usuario>(`${this.api}/usuarios/${id}`, datos);
  }

  eliminarUsuario(id: number) {
    return this.http.delete<void>(`${this.api}/usuarios/${id}`);
  }
}
