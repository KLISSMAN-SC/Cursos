// ng serve carga las mismas rutas de proxy.conf.json y añade el manejo de errores.
const routes = require("./proxy.conf.json");

for (const [route, options] of Object.entries(routes)) {
  if (!route.startsWith("^/api/")) continue;
  options.configure = (proxy) => {
    proxy.on("proxyReq", (outgoing) => outgoing.removeHeader("cookie"));
    if (route.startsWith("^/api/pagos")) {
      proxy.on("error", (_error, _req, res) => {
        if (res.headersSent || res.writableEnded) return;
        res.writeHead(503, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ error: "PagoService no disponible" }));
      });
    }
  };
}

// Vite utiliza la primera coincidencia. Evitar que una API desconocida sirva la SPA.
routes["^/api(?:/|[?]|$)"] = { bypass: () => false };
module.exports = routes;
