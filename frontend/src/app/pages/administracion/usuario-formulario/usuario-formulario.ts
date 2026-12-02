import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin, of } from 'rxjs';
import {
  AdministracionService,
  Area,
  Rol
} from '../../../services/administracion.service';
import { mensajeError } from '../../../services/mensaje-error';

@Component({
  selector: 'app-usuario-formulario',
  standalone: false,
  templateUrl: './usuario-formulario.html',
  styleUrl: '../gestion.scss'
})
export class UsuarioFormulario implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly servicio = inject(AdministracionService);
  private readonly ruta = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private id: number | null = null;

  readonly editando = signal(false);
  readonly areas = signal<Area[]>([]);
  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(true);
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
    password: ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.maxLength(64)
    ]],
    areaId: [0, [Validators.min(1)]],
    rolIds: this.fb.nonNullable.control<number[]>([], Validators.required),
    activo: [true]
  });

  ngOnInit(): void {
    const parametro = this.ruta.snapshot.paramMap.get('id');

    if (parametro !== null) {
      this.id = Number(parametro);
      this.editando.set(true);

      this.formulario.controls.password.setValidators([
        Validators.minLength(8),
        Validators.maxLength(64)
      ]);
      this.formulario.controls.password.updateValueAndValidity();

      if (!Number.isSafeInteger(this.id) || this.id <= 0) {
        this.error.set('El identificador del usuario no es válido.');
        this.cargando.set(false);
        return;
      }
    }

    forkJoin({
      areas: this.servicio.listarAreas(),
      roles: this.servicio.listarRoles(),
      usuario: this.id !== null
        ? this.servicio.buscarUsuario(this.id)
        : of(null)
    }).pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: resultado => {
        const usuario = resultado.usuario;

        this.roles.set(resultado.roles);
        this.areas.set(resultado.areas.filter(area =>
          area.activo || area.id === usuario?.areaId
        ));

        if (usuario) {
          this.formulario.setValue({
            nombres: usuario.nombres,
            apellidos: usuario.apellidos,
            correo: usuario.correo,
            password: '',
            areaId: usuario.areaId,
            rolIds: [...usuario.rolIds],
            activo: usuario.activo
          });
        }
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo cargar el formulario.'));
      }
    });
  }

  tieneRol(id: number): boolean {
    return this.formulario.controls.rolIds.value.includes(id);
  }

  alternarRol(id: number, marcado: boolean): void {
    const control = this.formulario.controls.rolIds;

    const actuales = control.value.filter(rolId => rolId !== id);

    control.setValue(marcado ? [...actuales, id] : actuales);
    control.markAsTouched();
  }

  guardar(): void {
    if (this.guardando() || this.cargando()) {
      return;
    }

    this.error.set('');

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();

    const datos = {
      nombres: valores.nombres.trim(),
      apellidos: valores.apellidos.trim(),
      correo: valores.correo.trim(),
      password: valores.password ? valores.password : null,
      areaId: valores.areaId,
      rolIds: valores.rolIds,
      activo: valores.activo
    };

    const solicitud = this.id !== null
      ? this.servicio.actualizarUsuario(this.id, datos)
      : this.servicio.registrarUsuario(datos);

    this.guardando.set(true);

    solicitud.pipe(
      finalize(() => this.guardando.set(false))
    ).subscribe({
      next: () => {
        this.router.navigateByUrl('/administracion/usuarios');
      },
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(mensajeError(respuesta, 'No se pudo guardar el usuario.'));
      }
    });
  }
}
