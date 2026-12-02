import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared-module';
import { RequerimientosRoutingModule } from './requerimientos-routing-module';
import { Listado } from './listado/listado';
import { Formulario } from './formulario/formulario';
import { Detalle } from './detalle/detalle';
import { Aprobacion } from './aprobacion/aprobacion';

@NgModule({
  declarations: [
    Listado,
    Formulario,
    Detalle,
    Aprobacion
  ],
  imports: [
    SharedModule,
    RequerimientosRoutingModule
  ]
})
export class RequerimientosModule {}
