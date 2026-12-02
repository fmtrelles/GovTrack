import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { invitadoGuard } from '../../services/auth.guard';
import { Login } from './login/login';
import { Registro } from './registro/registro';

const routes: Routes = [
  {
    path: 'login',
    component: Login,
    canActivate: [invitadoGuard]
  },
  {
    path: 'registro',
    component: Registro,
    canActivate: [invitadoGuard]
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class AuthRoutingModule {}
