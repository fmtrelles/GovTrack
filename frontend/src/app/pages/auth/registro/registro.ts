import { Component, inject, OnInit, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import {
  AdministracionService,
  Area
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

function passwordsIguales(grupo: AbstractControl): ValidationErrors | null {
  const password = grupo.get('password')?.value;
  const confirmacion = grupo.get('confirmacion')?.value;

  return password && confirmacion && password !== confirmacion
    ? { passwordsDistintas: true }
    : null;
}

@Component({
  selector: 'app-registro',
  standalone: false,
  templateUrl: './registro.html',
  styleUrls: ['../login/login.scss', './registro.scss']
})
export class Registro implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly administracion = inject(AdministracionService);
  private readonly router = inject(Router);

  readonly areas = signal<Area[]>([]);
  readonly cargandoAreas = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');

  readonly formulario = this.fb.nonNullable.group({
    nombres: ['', [
      Validators.required,
      Validators.pattern(/\S/),
      Validators.maxLength(100)
    ]],
    apellidos: ['', [
      Validators.required,
      Validators.pattern(/\S/),
      Validators.maxLength(100)
    ]],
    correo: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(150)
    ]],
    areaId: [0, [Validators.min(1)]],
    password: ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.maxLength(64)
    ]],
    confirmacion: ['', [Validators.required]]
  }, { validators: passwordsIguales });

  ngOnInit(): void {
    this.administracion.listarAreasActivas().pipe(
      finalize(() => this.cargandoAreas.set(false))
    ).subscribe({
      next: areas => this.areas.set(areas),
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudieron cargar las áreas.'));
      }
    });
  }

  registrar(): void {
    if (this.guardando()) {
      return;
    }

    this.error.set('');

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.guardando.set(true);

    const datos = this.formulario.getRawValue();

    this.auth.registrar({
      nombres: datos.nombres.trim(),
      apellidos: datos.apellidos.trim(),
      correo: datos.correo.trim(),
      password: datos.password,
      areaId: datos.areaId
    }).pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.router.navigateByUrl('/requerimientos');
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo completar el registro.'));
      }
    });
  }
}
