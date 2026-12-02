import { HttpErrorResponse } from '@angular/common/http';

export function mensajeError(
  respuesta: HttpErrorResponse,
  porDefecto: string
): string {
  if (respuesta.status === 0) {
    return 'No se pudo conectar con el servidor. Verifica que esté funcionando.';
  }

  const mensaje = respuesta.error?.mensaje;

  return typeof mensaje === 'string' && mensaje.trim()
    ? mensaje
    : porDefecto;
}
