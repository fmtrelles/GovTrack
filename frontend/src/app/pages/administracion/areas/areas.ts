import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import {
  AdministracionService,
  Area
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

@Component({
  selector: 'app-areas',
  standalone: false,
  templateUrl: './areas.html',
  styleUrl: '../gestion.scss'
})
export class Areas implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly servicio = inject(AdministracionService);

  readonly areas = signal<Area[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly editandoId = signal<number | null>(null);
  readonly error = signal('');
  readonly exito = signal('');

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      Validators.pattern(/\S/),
      Validators.maxLength(100)
    ]],
    siglas: ['', [
      Validators.required,
      Validators.pattern(/^[A-Za-z0-9]+$/),
      Validators.maxLength(20)
    ]],
    activo: [true]
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);

    this.servicio.listarAreas().pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: datos => this.areas.set(datos),
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudieron cargar las áreas.'));
      }
    });
  }

  editar(area: Area): void {
    this.error.set('');
    this.exito.set('');
    this.editandoId.set(area.id);

    this.formulario.setValue({
      nombre: area.nombre,
      siglas: area.siglas,
      activo: area.activo
    });
  }

  cancelar(): void {
    this.editandoId.set(null);
    this.formulario.reset({ nombre: '', siglas: '', activo: true });
  }

  guardar(): void {
    if (this.guardando()) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();
    const id = this.editandoId();

    const datos = {
      nombre: valores.nombre.trim(),
      siglas: valores.siglas.trim().toUpperCase(),
      activo: valores.activo
    };

    const solicitud = id !== null
      ? this.servicio.actualizarArea(id, datos)
      : this.servicio.registrarArea(datos);

    this.guardando.set(true);

    solicitud.pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.exito.set(id !== null ? 'Área actualizada correctamente.' : 'Área registrada correctamente.');
        this.cancelar();
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo guardar el área.'));
      }
    });
  }

  eliminar(area: Area): void {
    if (!window.confirm(`¿Deseas eliminar el área ${area.nombre}?`)) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    this.servicio.eliminarArea(area.id).subscribe({
      next: () => {
        if (this.editandoId() === area.id) {
          this.cancelar();
        }

        this.exito.set('Área eliminada correctamente.');
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo eliminar el área.'));
      }
    });
  }
}
