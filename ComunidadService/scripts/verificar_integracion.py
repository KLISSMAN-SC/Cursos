"""Pruebas aisladas sin credenciales reales ni base de datos. Ejecutar como módulo."""
import io
import json
import threading
import time
import unittest
from contextlib import redirect_stdout
from http.server import BaseHTTPRequestHandler, HTTPServer
from types import SimpleNamespace
from unittest.mock import Mock

import jwt
from cryptography.hazmat.primitives.asymmetric.rsa import generate_private_key
from fastapi import Depends, FastAPI
from fastapi.testclient import TestClient

from app.core.config import Settings
from app.core.security import Principal, current_principal, require_admin, require_student
from scripts.prueba_ttl import probar


class Sesion(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.key = generate_private_key(65537, 2048)
        jwk = json.loads(jwt.algorithms.RSAAlgorithm.to_jwk(cls.key.public_key()))
        jwk.update(kid="local", use="sig", alg="RS256")

        class Claves(BaseHTTPRequestHandler):
            def do_GET(self):
                if self.path != "/oauth2/jwks":
                    self.send_error(404)
                    return
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(json.dumps({"keys": [jwk]}).encode())

            def log_message(self, *args):
                pass

        server = HTTPServer(("127.0.0.1", 0), Claves)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        cls.addClassCleanup(server.server_close)
        cls.addClassCleanup(server.shutdown)
        api = FastAPI()
        api.state.settings = Settings(
            _env_file=None, jwt_jwks_url=f"http://127.0.0.1:{server.server_port}/oauth2/jwks",
            jwt_issuer="http://localhost:8081", jwt_audience="aulabreve-api",
        )

        @api.get("/api/v1/sesion", response_model=Principal)
        def sesion(p: Principal = Depends(current_principal)):
            return p

        @api.get("/estudiante")
        def estudiante(p=Depends(require_student)):
            return p.id

        @api.get("/moderador")
        def moderador(p=Depends(require_admin)):
            return p.id

        cls.client = TestClient(api)
        cls.addClassCleanup(cls.client.close)

    def pedir(self, ruta="/api/v1/sesion", clave=None, **cambios):
        claims = dict(sub="7", roles=["ESTUDIANTE"], iss="http://localhost:8081",
                      aud=["aulabreve-api"], exp=int(time.time()) + 180)
        claims.update(cambios)
        token = jwt.encode(claims, clave or self.key, algorithm="RS256", headers={"kid": "local"})
        return self.client.get(ruta, headers={"Authorization": "Bearer " + token})

    def test_sesion(self):
        self.assertEqual(self.pedir().json(), {"id": 7, "rol": "ESTUDIANTE"})
        self.assertEqual(self.client.get("/api/v1/sesion").status_code, 401)

    def test_rechazos(self):
        for cambio in [dict(iss="otro"), dict(aud="otro"), dict(exp=1), dict(sub="abc"),
                       dict(roles="ADMIN"), dict(clave=generate_private_key(65537, 2048))]:
            self.assertEqual(self.pedir(**cambio).status_code, 401)

    def test_permisos(self):
        self.assertEqual(self.pedir("/moderador").status_code, 403)
        self.assertEqual(self.pedir(roles=["ADMIN_CATALOGO"]).status_code, 403)
        self.assertEqual(self.pedir("/estudiante", roles=["MODERADOR_COMUNIDAD"]).status_code, 403)
        for ruta in ("/estudiante", "/moderador"):
            r = self.pedir(ruta, roles=["ESTUDIANTE", "MODERADOR_COMUNIDAD"])
            self.assertEqual(r.status_code, 200)


class RetencionSimulada(unittest.TestCase):
    def simular(self, caducidad, consumidores=0):
        tiempo = [0]

        def esperar(segundos):
            tiempo[0] += segundos

        canal = Mock()
        canal.queue_declare.side_effect = lambda **kw: SimpleNamespace(method=SimpleNamespace(
            message_count=int(tiempo[0] < caducidad), consumer_count=consumidores))
        with redirect_stdout(io.StringIO()):
            probar(canal, lambda: tiempo[0], esperar)
        args = canal.queue_declare.call_args_list[0].kwargs["arguments"]
        self.assertEqual(args, {"x-message-ttl": 60000})
        canal.basic_publish.assert_called_once()

    def test_expiracion(self):
        self.simular(60)
        self.simular(65)

    def test_no_acepta_resultados_incorrectos(self):
        for args in [(30,), (100,), (60, 1)]:
            with self.assertRaises(RuntimeError):
                self.simular(*args)


if __name__ == "__main__":
    unittest.main(verbosity=2)
