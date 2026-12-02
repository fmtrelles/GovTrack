import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { rolGuard } from '../../services/rol.guard';
import { Listado } from './listado/listado';
import { Formulario } from './formulario/formulario';
import { Detalle } from './detalle/detalle';
import { Aprobacion } from './aprobacion/aprobacion';

const routes: Routes = [
  {
    path: '',
    component: Listado
  },
  {
    path: 'nuevo',
    component: Formulario,
    canActivate: [rolGuard],
    data: {
      roles: ['SOLICITANTE', 'ADMINISTRADOR']
    }
  },
  {
    path: ':id/editar',
    component: Formulario,
    canActivate: [rolGuard],
    data: {
      roles: ['SOLICITANTE', 'ADMINISTRADOR']
    }
  },
  {
    path: ':id/aprobacion',
    component: Aprobacion,
    canActivate: [rolGuard],
    data: {
      roles: ['SUPERVISOR', 'ADMINISTRADOR']
    }
  },
  {
    path: ':id',
    component: Detalle
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class RequerimientosRoutingModule {}
