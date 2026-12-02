import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared-module';
import { AdministracionRoutingModule } from './administracion-routing-module';
import { Administracion } from './administracion';
import { Usuarios } from './usuarios/usuarios';
import { UsuarioFormulario } from './usuario-formulario/usuario-formulario';
import { Areas } from './areas/areas';
import { Tipos } from './tipos/tipos';
import { Prioridades } from './prioridades/prioridades';

@NgModule({
  declarations: [
    Administracion,
    Usuarios,
    UsuarioFormulario,
    Areas,
    Tipos,
    Prioridades
  ],
  imports: [
    SharedModule,
    AdministracionRoutingModule
  ]
})
export class AdministracionModule {}
