"""Consulta de diagnóstico desde el contenedor de Comunidad, sin mostrar credenciales."""
import argparse
import json
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

from app.clients.catalogo import AccessRight
from app.core.config import Settings


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("estudiante_id", type=int)
    parser.add_argument("curso_id", type=int)
    args = parser.parse_args()
    cfg = Settings()
    base = cfg.catalogo_base_url.rstrip("/")
    token = cfg.catalogo_service_token.get_secret_value()
    if not token or not base:
        raise SystemExit("Falta configurar la conexión de Comunidad a Catálogo")
    url = f"{base}/api/v1/derechos?{urlencode(vars(args))}"
    req = Request(url, headers={"Authorization": f"Bearer {token}"})
    try:
        with urlopen(req, timeout=cfg.catalogo_timeout) as response:
            derecho = AccessRight.model_validate(json.load(response))
    except HTTPError as err:
        raise SystemExit(f"Respuesta HTTP {err.code} de Catálogo") from err
    except (URLError, OSError, ValueError) as err:
        raise SystemExit("Catálogo no disponible o respuesta inválida") from err
    if (derecho.estudiante_id, derecho.curso_id) != (args.estudiante_id, args.curso_id):
        raise SystemExit("La respuesta no corresponde al estudiante y curso enviados")
    print(derecho.model_dump_json())


if __name__ == "__main__":
    main()
