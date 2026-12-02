import { Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { mensajeError } from '../../../services/mensaje-error';
import {
  AccionDisponible,
  claseEstado,
  Requerimiento,
  RequerimientoService,
  Seguimiento
} from '../../../services/requerimiento.service';

@Component({
  selector: 'app-detalle',
  standalone: false,
  templateUrl: './detalle.html',
  styleUrl: './detalle.scss'
})
export class Detalle implements OnInit {
  private readonly servicio = inject(RequerimientoService);
  private readonly auth = inject(AuthService);
  private readonly ruta = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly requerimiento = signal<Requerimiento | null>(null);
  readonly seguimientos = signal<Seguimiento[]>([]);
  readonly acciones = signal<AccionDisponible[]>([]);
  readonly cargando = signal(true);
  readonly procesando = signal(false);
  readonly puedeModificar = signal(false);
  readonly puedeEliminar = signal(false);
  readonly puedeAprobar = signal(false);
  readonly error = signal('');
  readonly exito = signal('');

  readonly observacion = new FormControl('', {
    nonNullable: true,
    validators: [Validators.maxLength(800)]
  });

  ngOnInit(): void {
    const id = Number(this.ruta.snapshot.paramMap.get('id'));

    if (!Number.isSafeInteger(id) || id <= 0) {
      this.error.set('El identificador del requerimiento no es válido.');
      this.cargando.set(false);
      return;
    }

    forkJoin({
      requerimiento: this.servicio.buscarPorId(id),
      seguimientos: this.servicio.listarSeguimientos(id)
    }).pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: resultado => {
        this.actualizarVista(resultado.requerimiento);
        this.seguimientos.set(resultado.seguimientos);
      },
      error: (respuesta: HttpErrorResponse) => {
        if (respuesta.status === 404) {
          this.error.set('El requerimiento no existe.');
        } else if (respuesta.status === 403) {
          this.error.set('No tienes permiso para consultar este requerimiento.');
        } else {
          this.error.set(mensajeError(respuesta, 'No se pudo cargar el requerimiento.'));
        }
      }
    });
  }

  claseEstado(estado: string): string {
    return claseEstado(estado);
  }

  ejecutar(accion: AccionDisponible): void {
    const item = this.requerimiento();

    if (!item || this.procesando()) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    const texto = this.observacion.value.trim();

    if (accion.observacionObligatoria && !texto) {
      this.error.set('Escribe una observación para realizar esta acción.');
      return;
    }

    if (this.observacion.invalid) {
      this.error.set('La observación no debe superar los 800 caracteres.');
      return;
    }

    if (accion.confirmacion && !window.confirm(accion.confirmacion)) {
      return;
    }

    this.procesando.set(true);

    this.servicio.ejecutarAccion(item.id, accion.accion, texto).pipe(
      finalize(() => this.procesando.set(false))
    ).subscribe({
      next: actualizado => {
        this.actualizarVista(actualizado);
        this.observacion.reset();
        this.exito.set(`El requerimiento ahora se encuentra ${actualizado.estado}.`);
        this.cargarSeguimientos(actualizado.id);
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo completar la acción.'));
      }
    });
  }

  eliminar(): void {
    const item = this.requerimiento();

    if (!item || !this.puedeEliminar() || this.procesando()) {
      return;
    }

    const confirmado = window.confirm(
      `¿Deseas eliminar el requerimiento ${item.codigo}? Esta acción no se puede deshacer.`
    );

    if (!confirmado) {
      return;
    }

    this.error.set('');
    this.exito.set('');
    this.procesando.set(true);

    this.servicio.eliminar(item.id).pipe(
      finalize(() => this.procesando.set(false))
    ).subscribe({
      next: () => {
        this.router.navigateByUrl('/requerimientos');
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo eliminar el requerimiento.'));
      }
    });
  }

  private actualizarVista(item: Requerimiento): void {
    const usuario = this.auth.obtenerUsuario();

    this.requerimiento.set(item);
    this.puedeModificar.set(this.servicio.puedeModificar(usuario, item));
    this.puedeEliminar.set(this.servicio.puedeEliminar(usuario, item));
    this.puedeAprobar.set(this.servicio.puedeAprobar(usuario, item));
    this.acciones.set(this.servicio.accionesDisponibles(usuario, item));
  }

  private cargarSeguimientos(id: number): void {
    this.servicio.listarSeguimientos(id).subscribe({
      next: datos => this.seguimientos.set(datos)
    });
  }
}
