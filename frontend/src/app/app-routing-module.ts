import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { Layout } from './layout/layout';
import { authGuard } from './services/auth.guard';
import { rolGuard } from './services/rol.guard';

const routes: Routes = [
  {
    path: '',
    component: Layout,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      {
        path: 'requerimientos',
        loadChildren: () => import('./pages/requerimientos/requerimientos-module')
          .then(modulo => modulo.RequerimientosModule)
      },
      {
        path: 'administracion',
        canMatch: [rolGuard],
        data: {
          roles: ['ADMINISTRADOR']
        },
        loadChildren: () => import('./pages/administracion/administracion-module')
          .then(modulo => modulo.AdministracionModule)
      },
      {
        path: '',
        redirectTo: 'requerimientos',
        pathMatch: 'full'
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'requerimientos'
  }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
