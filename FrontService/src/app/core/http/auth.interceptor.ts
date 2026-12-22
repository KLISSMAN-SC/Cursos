import { HttpErrorResponse, HttpInterceptorFn } from "@angular/common/http";
import { inject } from "@angular/core";
import { catchError, throwError } from "rxjs";
import { Session, USUARIOS_API } from "../auth/session.service";

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const url = new URL(request.url, window.location.origin);
  if (url.origin !== window.location.origin || request.headers.has("Authorization")) return next(request);

  const path = url.pathname;
  const usuario = path === `${USUARIOS_API}/me` || path === `${USUARIOS_API}/me/password`;
  const comunidad = path.startsWith("/api/comunidad/api/v1/");
  const progreso = path.startsWith("/api/progreso/");
  const catalogoAdmin = path === "/api/catalogo/admin" || path.startsWith("/api/catalogo/admin/");
  const pagos = path === "/api/pagos" || path.startsWith("/api/pagos/");
  if (!(usuario || comunidad || progreso || catalogoAdmin || pagos)) return next(request);

  const session = inject(Session);
  const token = session.accessToken();
  if (!token) return next(request);

  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((error: HttpErrorResponse) => {
      // Un rechazo de Comunidad, Catálogo o Pago no invalida la sesión global.
      if ((usuario || progreso) && error.status === 401) session.invalidateToken(token);
      return throwError(() => error);
    }),
  );
};
