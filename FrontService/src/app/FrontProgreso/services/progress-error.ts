import { HttpErrorResponse } from "@angular/common/http";

export function progressError(error: HttpErrorResponse, fallback: string): string {
  if (error.status === 0)
    return "No pudimos conectar con Progreso. Revisa que el servicio esté disponible.";
  if (error.status === 401)
    return "Tu sesión expiró. Inicia sesión nuevamente.";
  if (error.status === 403)
    return "Tu cuenta no tiene acceso a este curso.";
  if (error.status === 404)
    return "No encontramos este curso o su contenido.";
  if (error.status === 503)
    return "El catálogo no está disponible para validar tu acceso. Inténtalo más tarde.";
  if (typeof error.error?.message === "string") return error.error.message;
  if (typeof error.error?.detail === "string") return error.error.detail;
  return fallback;
}
