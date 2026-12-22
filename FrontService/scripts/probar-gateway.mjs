// Solo GET sin credenciales. No registra usuarios ni genera compras.
const base = new URL(process.argv[2] ?? "http://localhost:4200");
const pruebas = [
  ["/usuarios/mi-cuenta", 200, "text/html"],
  ["/api/usuarios/me", 401],
  ["/api/catalogo/courses?page=0&size=1", 200, "application/json"],
  ["/api/catalogo/admin/courses", 401],
  ["/api/catalogo/internal/progreso/cursos", 404],
  ["/api/pagos", 503, "application/json"],
];

console.log("Gateway del frontend en", base.origin);
for (const [ruta, esperado, tipo] of pruebas) {
  try {
    const respuesta = await fetch(new URL(ruta, base), {
      redirect: "manual",
      signal: AbortSignal.timeout(10000),
      headers: { Accept: tipo ?? "application/json" },
    });
    const contenido = respuesta.headers.get("content-type") ?? "";
    if (respuesta.status !== esperado || (tipo && !contenido.includes(tipo))) {
      throw new Error(`se esperaba ${esperado} ${tipo ?? ""} y llegó ${respuesta.status} ${contenido}`);
    }
    if (ruta === "/api/pagos") {
      if ((await respuesta.json()).error !== "PagoService no disponible") {
        throw new Error("el 503 no coincide con la respuesta prevista del gateway");
      }
      console.log("PENDIENTE 503", ruta, "— el gateway responde, falta el backend de Pago");
    } else {
      console.log("OK", respuesta.status, ruta);
    }
  } catch (error) {
    process.exitCode = 1;
    console.error("ERROR", ruta, error.message);
  }
}
