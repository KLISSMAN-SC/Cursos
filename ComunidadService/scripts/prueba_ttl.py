"""Demostración aislada. No modifica las colas de trabajo."""
import time
from datetime import datetime, timezone
from uuid import uuid4

TTL_MS = 60000

def probar(channel, reloj=time.monotonic, esperar=time.sleep):
    cola = "demo.retencion." + uuid4().hex
    channel.queue_declare(queue=cola, durable=False, exclusive=True,
                          arguments={"x-message-ttl": TTL_MS})
    channel.confirm_delivery()
    inicio = reloj()
    channel.basic_publish(exchange="", routing_key=cola,
                          body=b"Prueba de retencion AulaBreve", mandatory=True)
    print(f"Cola {cola} | x-message-ttl={TTL_MS} ms", flush=True)

    def medir():
        estado = channel.queue_declare(queue=cola, passive=True).method
        segundos = reloj() - inicio
        print(f"{datetime.now(timezone.utc).isoformat(timespec='seconds')} | "
              f"+{segundos:.1f}s | mensajes={estado.message_count} | "
              f"consumidores={estado.consumer_count}", flush=True)
        if estado.consumer_count:
            raise RuntimeError("Prueba inválida: se detectó un consumidor")
        return segundos, estado.message_count

    t, n = medir()
    if n != 1 or t >= 55:
        raise RuntimeError("No se confirmó el mensaje inicial a tiempo")
    esperar(55 - t)
    t, n = medir()
    if n != 1 or t >= 60:
        raise RuntimeError("No se pudo confirmar el mensaje justo antes del minuto")
    esperar(61 - t)
    while True:
        t, n = medir()
        if n == 0 and t >= 60:
            print("OK: mensaje expirado sin consumo. La cola aún existe.", flush=True)
            return
        if t >= 90 or n != 1:
            raise RuntimeError("No se verificó la expiración esperada")
        esperar(2)


if __name__ == "__main__":
    from app.core.config import Settings
    from app.events.worker import connect

    conexion = connect(Settings())
    try:
        probar(conexion.channel(), esperar=conexion.sleep)
    finally:
        if conexion.is_open:
            conexion.close()
