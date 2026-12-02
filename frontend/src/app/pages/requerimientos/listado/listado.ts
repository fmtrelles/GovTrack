import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { finalize, forkJoin } from 'rxjs';
import {
  Catalogos,
  claseEstado,
  Requerimiento,
  RequerimientoService
} from '../../../services/requerimiento.service';

@Component({
  selector: 'app-listado',
  standalone: false,
  templateUrl: './listado.html',
  styleUrl: './listado.scss'
})
export class Listado implements OnInit {
  private readonly servicio = inject(RequerimientoService);

  readonly catalogos = signal<Catalogos | null>(null);
  readonly requerimientos = signal<Requerimiento[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(false);
  readonly error = signal('');

  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();

    if (!texto) {
      return this.requerimientos();
    }

    return this.requerimientos().filter(item =>
      [item.codigo, item.titulo, item.solicitante, item.responsable ?? '']
        .some(valor => valor.toLowerCase().includes(texto))
    );
  });

  ngOnInit(): void {
    this.cargando.set(true);

    forkJoin({
      catalogos: this.servicio.obtenerCatalogos(),
      requerimientos: this.servicio.listar()
    }).pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: resultado => {
        this.catalogos.set(resultado.catalogos);
        this.requerimientos.set(resultado.requerimientos);
      },
      error: () => {
        this.error.set('No se pudo cargar la información. Intenta recargar la página.');
      }
    });
  }

  filtrar(estadoId: string): void {
    this.cargando.set(true);
    this.error.set('');

    this.servicio.listar(estadoId).pipe(
      finalize(() => this.cargando.set(false))
    ).subscribe({
      next: datos => this.requerimientos.set(datos),
      error: () => {
        this.requerimientos.set([]);
        this.error.set('No se pudo consultar los requerimientos.');
      }
    });
  }

  claseEstado(estado: string): string {
    return claseEstado(estado);
  }
}
