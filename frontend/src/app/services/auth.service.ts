import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';

interface LoginSolicitud {
  correo: string;
  password: string;
}

export interface RegistroSolicitud {
  nombres: string;
  apellidos: string;
  correo: string;
  password: string;
  areaId: number;
}

interface AuthRespuesta {
  token: string;
  tipo: string;
  correo: string;
  usuarioId: number;
  nombre: string;
  area: string;
  roles: string[];
}

export interface UsuarioSesion {
  usuarioId: number;
  nombre: string;
  correo: string;
  area: string;
  roles: string[];
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/auth`;

  iniciarSesion(datos: LoginSolicitud) {
    this.cerrarSesion();

    return this.http.post<AuthRespuesta>(`${this.url}/login`, datos).pipe(
      tap(respuesta => this.guardarSesion(respuesta))
    );
  }

  registrar(datos: RegistroSolicitud) {
    this.cerrarSesion();

    return this.http.post<AuthRespuesta>(`${this.url}/register`, datos).pipe(
      tap(respuesta => this.guardarSesion(respuesta))
    );
  }

  obtenerToken(): string | null {
    return sessionStorage.getItem('govtrack_token');
  }

  obtenerUsuario(): UsuarioSesion | null {
    const datos = sessionStorage.getItem('govtrack_usuario');

    if (!datos) {
      return null;
    }

    try {
      return JSON.parse(datos) as UsuarioSesion;
    } catch {
      return null;
    }
  }

  estaAutenticado(): boolean {
    const token = this.obtenerToken();

    return token !== null
      && this.obtenerUsuario() !== null
      && !this.tokenExpirado(token);
  }

  tieneRol(...roles: string[]): boolean {
    const usuario = this.obtenerUsuario();

    return usuario !== null
      && usuario.roles.some(rol => roles.includes(rol));
  }

  cerrarSesion(): void {
    sessionStorage.removeItem('govtrack_token');
    sessionStorage.removeItem('govtrack_usuario');
  }

  private guardarSesion(respuesta: AuthRespuesta): void {
    const usuario: UsuarioSesion = {
      usuarioId: respuesta.usuarioId,
      nombre: respuesta.nombre,
      correo: respuesta.correo,
      area: respuesta.area,
      roles: respuesta.roles
    };

    sessionStorage.setItem('govtrack_token', respuesta.token);
    sessionStorage.setItem('govtrack_usuario', JSON.stringify(usuario));
  }

  private tokenExpirado(token: string): boolean {
    try {
      const contenido = token.split('.')[1]
        .replace(/-/g, '+')
        .replace(/_/g, '/');

      const datos = JSON.parse(atob(contenido)) as { exp?: number };

      return typeof datos.exp === 'number'
        && datos.exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }
}
