import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import {
  AdministracionService,
  TipoRequerimiento
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

@Component({
  selector: 'app-tipos',
  standalone: false,
  templateUrl: './tipos.html',
  styleUrl: '../gestion.scss'
})
export class Tipos implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly servicio = inject(AdministracionService);

  readonly tipos = signal<TipoRequerimiento[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly editandoId = signal<number | null>(null);
  readonly error = signal('');
  readonly exito = signal('');

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      Validators.pattern(/\S/),
      Validators.maxLength(80)
    ]],
    descripcion: ['', [Validators.maxLength(250)]],
    activo: [true]
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);

    this.servicio.listarTipos().pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: datos => this.tipos.set(datos),
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudieron cargar los tipos de requerimiento.'));
      }
    });
  }

  editar(tipo: TipoRequerimiento): void {
    this.error.set('');
    this.exito.set('');
    this.editandoId.set(tipo.id);

    this.formulario.setValue({
      nombre: tipo.nombre,
      descripcion: tipo.descripcion ?? '',
      activo: tipo.activo
    });
  }

  cancelar(): void {
    this.editandoId.set(null);
    this.formulario.reset({ nombre: '', descripcion: '', activo: true });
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
      descripcion: valores.descripcion.trim(),
      activo: valores.activo
    };

    const solicitud = id !== null
      ? this.servicio.actualizarTipo(id, datos)
      : this.servicio.registrarTipo(datos);

    this.guardando.set(true);

    solicitud.pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.exito.set(id !== null ? 'Tipo actualizado correctamente.' : 'Tipo registrado correctamente.');
        this.cancelar();
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo guardar el tipo de requerimiento.'));
      }
    });
  }

  eliminar(tipo: TipoRequerimiento): void {
    if (!window.confirm(`¿Deseas eliminar el tipo ${tipo.nombre}?`)) {
      return;
    }

    this.error.set('');
    this.exito.set('');

    this.servicio.eliminarTipo(tipo.id).subscribe({
      next: () => {
        if (this.editandoId() === tipo.id) {
          this.cancelar();
        }

        this.exito.set('Tipo eliminado correctamente.');
        this.cargar();
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo eliminar el tipo de requerimiento.'));
      }
    });
  }
}
