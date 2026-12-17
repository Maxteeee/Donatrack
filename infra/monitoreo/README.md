# Monitoreo y recuperación local

Las seis aplicaciones exponen `GET /actuator/health/liveness` en su puerto habitual. Devuelve solo `{"status":"UP"}` sin autenticación. Usa el estado interno de Spring Boot y el mismo servidor HTTP que atiende las solicitudes; no consulta MySQL, MongoDB, RabbitMQ ni proveedores externos. Los endpoints `/health` anteriores se mantienen.

Docker consulta ese endpoint con `curl` cada **30 segundos**, con timeout de **5 segundos**, **3 fallos consecutivos** y **90 segundos de gracia de arranque**. Los tiempos se comparten en `x-app-healthcheck` del Compose. `curl` limita cada solicitud a 3 segundos.

## Puesta en marcha y estado

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs --tail 50 autoheal
```

Docker Desktop y `docker compose ps` muestran `starting`, `healthy` o `unhealthy`. Solo el frontend publica su puerto en el host; para consultar el liveness de un backend:

```powershell
docker compose exec donaciones-service curl -fsS http://localhost:8080/actuator/health/liveness
```

## Reinicios y políticas

- **Proceso terminado:** Docker lo vuelve a iniciar con la política predeterminada `unless-stopped`.
- **Proceso bloqueado:** después de que Docker lo declare `unhealthy`, Autoheal solicita su reinicio. Revisa cada 10 segundos y deja el evento en sus logs.
- **Detención manual:** `docker compose stop <servicio>` lo mantiene detenido. Autoheal observa únicamente contenedores en ejecución. Para volver a iniciarlo: `docker compose start <servicio>`.
- **Dependencia caída:** el liveness sigue en UP mientras la aplicación responda y su estado interno sea correcto. Los fallos de integración se investigan con los logs, métricas y trazas existentes.

En `.env` se pueden configurar:

| Variable | Predeterminado | Efecto |
| --- | --- | --- |
| `APP_RESTART_POLICY` | `unless-stopped` | Política Docker de las seis aplicaciones. También admite `no`, `always` u `on-failure:3`. |
| `APP_AUTOHEAL_ENABLED` | `true` | Etiqueta las seis aplicaciones para reiniciar por unhealthy. Usar `false` para desactivarlo. |

Para desactivar **ambos** mecanismos, establecer `APP_RESTART_POLICY=no` y `APP_AUTOHEAL_ENABLED=false`. Aplicar los cambios recreando las aplicaciones:

```powershell
docker compose up -d --no-deps donaciones-service notificaciones-service incentivos-service autenticacion-service logistica-service frontend
```

Los healthchecks continúan funcionando aunque se desactive la recuperación. Para reactivarla, restaurar los valores predeterminados y ejecutar el mismo comando. Autoheal mantiene su propia política `unless-stopped`.

## Alcance y diagnóstico

Autoheal usa una imagen fijada por digest y se conecta al motor mediante `/var/run/docker.sock`, sin publicar puertos ni usar red. Selecciona únicamente los contenedores con `donatrack.autoheal=true`. Las bases, brokers, almacenamiento y observabilidad mantienen sus healthchecks y políticas anteriores.

Para ver cuándo se reinició una aplicación:

```powershell
docker inspect --format '{{.State.StartedAt}}' incentivos-service
docker compose logs --tail 50 autoheal
```

`StartedAt` permite comprobar la recuperación tanto para reinicios de Docker como de Autoheal; `RestartCount` no cuenta necesariamente los reinicios pedidos por la API de Autoheal. La detección de un bloqueo requiere varios chequeos y el reinicio incluye el tiempo de parada y de arranque; no es inmediato.

No se exponen `env`, `shutdown` ni otros endpoints administrativos. El endpoint de salud global y el de readiness conservan la autenticación. Esta configuración está pensada para el Compose local.

Referencias: [políticas de Docker](https://docs.docker.com/engine/containers/start-containers-automatically/), [Autoheal](https://github.com/willfarrell/docker-autoheal) y [probes de Spring Boot](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes).
