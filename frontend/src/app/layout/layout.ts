import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-layout',
  standalone: false,
  templateUrl: './layout.html',
  styleUrl: './layout.scss'
})
export class Layout {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly usuario = signal(this.auth.obtenerUsuario());

  puedeCrear(): boolean {
    return this.auth.tieneRol('SOLICITANTE', 'ADMINISTRADOR');
  }

  esAdministrador(): boolean {
    return this.auth.tieneRol('ADMINISTRADOR');
  }

  roles(): string {
    const nombres: Record<string, string> = {
      SOLICITANTE: 'Solicitante',
      RESPONSABLE: 'Responsable',
      SUPERVISOR: 'Supervisor',
      ADMINISTRADOR: 'Administrador'
    };

    return this.usuario()?.roles
      .map(rol => nombres[rol] ?? rol)
      .join(', ') ?? '';
  }

  cerrarSesion(): void {
    this.auth.cerrarSesion();
    this.router.navigateByUrl('/login');
  }
}
