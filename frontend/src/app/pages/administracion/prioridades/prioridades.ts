import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import {
  AdministracionService,
  Prioridad
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

@Component({
  selector: 'app-prioridades',
  standalone: false,
  templateUrl: './prioridades.html',
  styleUrl: '../gestion.scss'
})
export class Prioridades implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly servicio = inject(AdministracionService);

  readonly prioridades = signal<Prioridad[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly editandoId = signal<number | null>(null);
  readonly error = signal('');
  readonly exito = signal('');

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      Validators.pattern(/\S/),
      Validators.maxLength(50)
    ]],
    nivel: [1, [
      Validators.required,
      Validators.min(1),
      Validators.max(99)
    ]],
    descripcion: ['', [Validators.maxLength(250)]],
    activo: [true]
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);

    this.servicio.listarPrioridades().pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: datos => this.prioridades.set(datos),
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudieron cargar las prioridades.'));
      }
    });
  }

  editar(prioridad: Prioridad): void {
    this.error.set('');
    this.exito.set('');
    this.editandoId.set(prioridad.id);

    this.formulario.setValue({
      nombre: prioridad.nombre,
      nivel: prioridad.nivel,
      descripcion: prioridad.descripcion ?? '',
      activo: prioridad.activo
    });
  }

  cancelar(): void {
    this.editandoId.set(null);
    this.formulario.reset({ nombre: '', nivel: 1, descripcion: '', activo: true });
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
      nivel: Number(valores.nivel),
      descripcion: valores.descripcion.trim(),
      activo: valores.activo
    };

    const solicitud = id !== null
      ? this.servicio.actualizarPrioridad(id, datos)
      : this.servicio.registrarPrioridad(datos);

    this.guardando.set(true);

    solicitud.pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.exito.set(id !== null ? 'Prioridad actualizada correctamente.' : 'Prioridad registrada correctamente.');
        this.cancelar();
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo guardar la prioridad.'));
      }
    });
  }

  eliminar(prioridad: Prioridad): void {
    if (!window.confirm(`¿Deseas eliminar la prioridad ${prioridad.nombre}?`)) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    this.servicio.eliminarPrioridad(prioridad.id).subscribe({
      next: () => {
        if (this.editandoId() === prioridad.id) {
          this.cancelar();
        }

        this.exito.set('Prioridad eliminada correctamente.');
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo eliminar la prioridad.'));
      }
    });
  }
}
