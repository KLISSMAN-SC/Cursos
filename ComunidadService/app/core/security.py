from functools import lru_cache
from pathlib import Path
from typing import Annotated, Literal

import jwt
from fastapi import Depends, HTTPException, Request
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, Field

from app.core.config import SERVICE_ROOT

MAX_ID = 9_007_199_254_740_991
bearer = HTTPBearer(auto_error=False, description="JWT emitido por UsuarioService")


class Principal(BaseModel):
    id: int = Field(gt=0, le=MAX_ID)
    rol: Literal["ESTUDIANTE", "ADMIN"]
    permisos: frozenset[str] = Field(exclude=True)


def unauthorized() -> HTTPException:
    return HTTPException(
        401, "La sesión no es válida o expiró.", headers={"WWW-Authenticate": "Bearer"}
    )


@lru_cache(maxsize=4)
def jwks_client(url: str) -> jwt.PyJWKClient:
    return jwt.PyJWKClient(url, timeout=4, lifespan=300)


def verification_key(settings, token: str):
    if settings.jwt_jwks_url:
        header = jwt.get_unverified_header(token)
        kid = header.get("kid")
        if header.get("alg") != "RS256" or not isinstance(kid, str) or not kid:
            raise unauthorized()
        try:
            return jwks_client(settings.jwt_jwks_url).get_signing_key_from_jwt(token).key
        except jwt.exceptions.PyJWKClientConnectionError as exc:
            raise HTTPException(503, "No se pudo consultar la clave pública de Usuario.") from exc
        except jwt.exceptions.PyJWKClientError as exc:
            raise unauthorized() from exc
        except (jwt.PyJWTError, OSError, ValueError) as exc:
            raise HTTPException(503, "Respuesta JWKS no disponible.") from exc

    # PEM solo en laboratorio explícito. No se usa si falla JWKS.
    path = Path(settings.jwt_public_key_file)
    if not path.is_absolute():
        path = SERVICE_ROOT / path
    try:
        return path.read_text(encoding="utf-8")
    except (OSError, ValueError) as exc:
        raise HTTPException(503, "Falta la clave pública de laboratorio.") from exc


def current_principal(
    request: Request,
    credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(bearer)],
) -> Principal:
    if credentials is None:
        raise unauthorized()
    settings = request.app.state.settings
    try:
        key = verification_key(settings, credentials.credentials)
        role_field = "roles" if settings.jwt_jwks_url else "rol"
        claims = jwt.decode(
            credentials.credentials,
            key,
            algorithms=["RS256"],
            issuer=settings.jwt_issuer,
            audience=settings.jwt_audience,
            options={"require": ["sub", "exp", "iss", "aud", role_field]},
            leeway=5,
        )
        subject = claims["sub"]
        if not isinstance(subject, str) or not subject.isascii() or not subject.isdecimal():
            raise unauthorized()
        identifier = int(subject)
        if not 0 < identifier <= MAX_ID:
            raise unauthorized()
        if settings.jwt_jwks_url:
            roles = claims["roles"]
            if not isinstance(roles, list) or not all(isinstance(r, str) for r in roles):
                raise unauthorized()
            permisos = frozenset(roles).intersection({"ESTUDIANTE", "MODERADOR_COMUNIDAD"})
            if not permisos:
                raise HTTPException(403, "La cuenta no tiene permisos en Comunidad.")
        else:
            if claims["rol"] not in ("ESTUDIANTE", "ADMIN"):
                raise unauthorized()
            permiso = "MODERADOR_COMUNIDAD" if claims["rol"] == "ADMIN" else "ESTUDIANTE"
            permisos = frozenset({permiso})
        rol = "ADMIN" if "MODERADOR_COMUNIDAD" in permisos else "ESTUDIANTE"
        return Principal(id=identifier, rol=rol, permisos=permisos)
    except jwt.InvalidKeyError as exc:
        raise HTTPException(503, "La configuración de autenticación no está disponible.") from exc
    except (jwt.InvalidTokenError, KeyError, ValueError, TypeError) as exc:
        raise unauthorized() from exc


def require_student(principal: Annotated[Principal, Depends(current_principal)]) -> Principal:
    if "ESTUDIANTE" not in principal.permisos:
        raise HTTPException(403, "Esta función requiere una cuenta de estudiante.")
    return principal


def require_admin(principal: Annotated[Principal, Depends(current_principal)]) -> Principal:
    if "MODERADOR_COMUNIDAD" not in principal.permisos:
        raise HTTPException(403, "Solo los administradores pueden moderar reseñas.")
    return principal
