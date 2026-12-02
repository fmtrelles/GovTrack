import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { Administracion } from './administracion';
import { Usuarios } from './usuarios/usuarios';
import { UsuarioFormulario } from './usuario-formulario/usuario-formulario';
import { Areas } from './areas/areas';
import { Tipos } from './tipos/tipos';
import { Prioridades } from './prioridades/prioridades';

const routes: Routes = [
  {
    path: '',
    component: Administracion,
    children: [
      {
        path: 'usuarios',
        component: Usuarios
      },
      {
        path: 'usuarios/nuevo',
        component: UsuarioFormulario
      },
      {
        path: 'usuarios/:id/editar',
        component: UsuarioFormulario
      },
      {
        path: 'areas',
        component: Areas
      },
      {
        path: 'tipos',
        component: Tipos
      },
      {
        path: 'prioridades',
        component: Prioridades
      },
      {
        path: '',
        redirectTo: 'usuarios',
        pathMatch: 'full'
      }
    ]
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class AdministracionRoutingModule {}
