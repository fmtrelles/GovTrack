import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { mensajeError } from '../../../services/mensaje-error';
import {
  claseEstado,
  Opcion,
  Requerimiento,
  RequerimientoService
} from '../../../services/requerimiento.service';

type Decision = 'APROBAR' | 'OBSERVAR';

@Component({
  selector: 'app-aprobacion',
  standalone: false,
  templateUrl: './aprobacion.html',
  styleUrl: './aprobacion.scss'
})
export class Aprobacion implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly servicio = inject(RequerimientoService);
  private readonly auth = inject(AuthService);
  private readonly ruta = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  private id = 0;

  readonly requerimiento = signal<Requerimiento | null>(null);
  readonly responsables = signal<Opcion[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly permitido = signal(false);
  readonly error = signal('');

  readonly hoy = new Date().toLocaleDateString('en-CA');

  readonly formulario = this.fb.nonNullable.group({
    decision: ['APROBAR' as Decision],
    responsableId: [0, [Validators.min(1)]],
    fechaLimiteAtencion: ['', [Validators.required]],
    observacion: ['', [Validators.maxLength(800)]]
  });

  ngOnInit(): void {
    this.id = Number(this.ruta.snapshot.paramMap.get('id'));

    if (!Number.isSafeInteger(this.id) || this.id <= 0) {
      this.error.set('El identificador del requerimiento no es válido.');
      this.cargando.set(false);
      return;
    }

    this.formulario.controls.decision.valueChanges.pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(decision => this.aplicarValidaciones(decision));

    forkJoin({
      requerimiento: this.servicio.buscarPorId(this.id),
      responsables: this.servicio.listarResponsables()
    }).pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: resultado => {
        const item = resultado.requerimiento;

        this.requerimiento.set(item);
        this.responsables.set(resultado.responsables);

        const autorizado = this.servicio.puedeAprobar(
          this.auth.obtenerUsuario(),
          item
        );

        this.permitido.set(autorizado);

        if (!autorizado) {
          this.error.set('Este requerimiento no está pendiente de aprobación o no puedes revisarlo.');
        } else if (resultado.responsables.length === 0) {
          this.error.set('No hay responsables activos. Solicita al administrador que registre uno.');
        }
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo cargar el requerimiento.'));
      }
    });
  }

  claseEstado(estado: string): string {
    return claseEstado(estado);
  }

  guardar(): void {
    if (!this.permitido() || this.guardando()) {
      return;
    }

    this.error.set('');

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const datos = this.formulario.getRawValue();
    const observacion = datos.observacion.trim();

    const solicitud = datos.decision === 'APROBAR'
      ? this.servicio.aprobar(this.id, {
        responsableId: datos.responsableId,
        fechaLimiteAtencion: datos.fechaLimiteAtencion,
        observacion
      })
      : this.servicio.ejecutarAccion(this.id, 'observar', observacion);

    this.guardando.set(true);

    solicitud.pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.router.navigate(['/requerimientos', this.id]);
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo registrar la revisión.'));
      }
    });
  }

  private aplicarValidaciones(decision: Decision): void {
    const controles = this.formulario.controls;

    if (decision === 'APROBAR') {
      controles.responsableId.setValidators([Validators.min(1)]);
      controles.fechaLimiteAtencion.setValidators([Validators.required]);
      controles.observacion.setValidators([Validators.maxLength(800)]);
    } else {
      controles.responsableId.clearValidators();
      controles.fechaLimiteAtencion.clearValidators();
      controles.observacion.setValidators([
        Validators.required,
        Validators.pattern(/\S/),
        Validators.maxLength(800)
      ]);
    }

    controles.responsableId.updateValueAndValidity();
    controles.fechaLimiteAtencion.updateValueAndValidity();
    controles.observacion.updateValueAndValidity();
  }
}
