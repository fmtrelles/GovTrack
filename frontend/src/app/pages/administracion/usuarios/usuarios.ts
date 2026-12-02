import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import {
  AdministracionService,
  Usuario
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

@Component({
  selector: 'app-usuarios',
  standalone: false,
  templateUrl: './usuarios.html',
  styleUrl: '../gestion.scss'
})
export class Usuarios implements OnInit {
  private readonly servicio = inject(AdministracionService);
  private readonly auth = inject(AuthService);

  readonly usuarios = signal<Usuario[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(true);
  readonly error = signal('');
  readonly exito = signal('');

  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();

    if (!texto) {
      return this.usuarios();
    }

    return this.usuarios().filter(usuario =>
      [usuario.nombres, usuario.apellidos, usuario.correo, usuario.area]
        .some(valor => valor.toLowerCase().includes(texto))
    );
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);

    this.servicio.listarUsuarios().pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: datos => this.usuarios.set(datos),
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudieron cargar los usuarios.'));
      }
    });
  }

  esUsuarioActual(usuario: Usuario): boolean {
    return this.auth.obtenerUsuario()?.usuarioId === usuario.id;
  }

  eliminar(usuario: Usuario): void {
    const confirmado = window.confirm(
      `¿Deseas eliminar a ${usuario.nombres} ${usuario.apellidos}?`
    );

    if (!confirmado) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    this.servicio.eliminarUsuario(usuario.id).subscribe({
      next: () => {
        this.exito.set('Usuario eliminado correctamente.');
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo eliminar el usuario.'));
      }
    });
  }
}
