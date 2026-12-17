# API Gateway (NGINX + njs + Consul Template)

Punto único de entrada a los microservicios. Aplica rate limiting y enruta a los upstreams de `upstreams.conf`. Los upstreams usan DNS `resolve` para tolerar recreaciones de contenedores. El frontend sigue exponiéndose en `8084`.

```
navegador -> frontend:8084 -> gateway:8088 -> servicios (DNS de Docker con `resolve`)
```

## Rutas

| Prefijo externo | Upstream | Ejemplo |
|---|---|---|
| `/api/donaciones/` | `donaciones_upstream` | `/api/donaciones/categorias` → `/categorias` |
| `/api/notificaciones/` | `notificaciones_upstream` | `/api/notificaciones/notificaciones` → `/notificaciones` |
| `/api/incentivos/` | `incentivos_upstream` | `/api/incentivos/api/ranking/actual` → `/api/ranking/actual` |
| `/api/logistica/` | `logistica_upstream` | `/api/logistica/camiones` → `/camiones` |
| `/api/auth/` | `autenticacion_upstream` | `/api/auth/login` → `/auth/login` |

El frontend usa `http://gateway:8088/api` como base de autenticación.

## Service discovery y fallback

- **consul-template:** corre junto a nginx, genera `/etc/nginx/upstreams/upstreams.conf` y ejecuta `nginx -t && nginx -s reload` si el resultado cambia. La plantilla actual no consulta el catálogo y es idéntica al archivo estático, por lo que Consul no altera el ruteo.
- **Upstreams DNS:** `gateway/consul-template/upstreams.ctmpl` y `gateway/nginx/upstreams.conf` definen `server <servicio>:<puerto> resolve` para los 5 backends, evitando IPs stale si se recrea un contenedor.
- **Resolver:** `resolver 127.0.0.11 valid=10s ipv6=off;` re-resuelve nombres de Docker.
- **Arranque sin Consul:** nginx arranca con el upstream estático y no depende de Consul.
- No se usa modo `exec` de consul-template (bloquearía el arranque sin primer render exitoso).

## Rate limiting

| Capa | Clave | Dónde | Variable |
|---|---|---|---|
| IP | `$binary_remote_addr` | Todas las rutas | `RATE_IP` / `BURST_IP` |
| Usuario | `u:<sub>` o `ip:<IP>` si el token no sirve | Rutas protegidas | `RATE_USER` / `BURST_USER` |
| Público | IP real | `login`, `registro`, `refresh` | `RATE_AUTH_PUBLIC` / `BURST_AUTH_PUBLIC` |

Las tres capas se declaran explícitamente en cada `location`. Un token ausente/inválido no se rechaza en el gateway (se limita por IP; el microservicio valida firma/exp). El `429` es JSON con `Retry-After`.

## Variables

| Variable | Default | Uso |
|---|---|---|
| `GATEWAY_PORT` | `8088` | Puerto publicado |
| `GATEWAY_SUBNET` | `172.30.0.0/24` | Subred interna Compose |
| `FRONTEND_IP` | `172.30.0.10` | Única IP confiable para `X-Forwarded-For` |
| `RATE_USER` / `BURST_USER` | `10r/s` / `20` | Capa por usuario |
| `RATE_IP` / `BURST_IP` | `30r/s` / `60` | Capa por IP |
| `RATE_AUTH_PUBLIC` / `BURST_AUTH_PUBLIC` | `5r/m` / `5` | Capa pública |
| `ZONE_SIZE` | `10m` | Zonas de memoria |
| `CLIENT_MAX_BODY_SIZE` | `10m` | Subidas |
| `RETRY_AFTER` | `5` | Header `Retry-After` |

Las variables `*_HOST/*_PORT` por servicio ya no se usan; los destinos se resuelven por DNS según `gateway/nginx/upstreams.conf`.

Aplicar cambios de config/límites:

```bash
docker compose up -d --build gateway
```

## IP real

El frontend reemplaza `X-Forwarded-For` por la IP de `getRemoteAddr()`. El gateway sólo confía en `FRONTEND_IP` (`set_real_ip_from`). Si la red `ddsi-net` ya existe sin la subred esperada:

```bash
docker compose down
docker network rm ddsi-net
docker compose up -d
```

## Agregar una ruta/servicio

1. Agregar upstream en `gateway/nginx/upstreams.conf` (fallback) y en `gateway/consul-template/upstreams.ctmpl`.
2. Agregar `location` en `gateway/nginx/nginx.conf.template` con las capas de rate limit, `include /etc/nginx/proxy_common.conf;` y `proxy_pass` al upstream.
3. Apuntar el cliente/frontend al nuevo prefijo.

## Probar

```bash
docker compose run --rm --no-deps --entrypoint njs gateway \
  -m -p /etc/nginx/njs /etc/nginx/tests/ratelimit.test.js

docker compose up -d --build
curl -i http://localhost:${GATEWAY_PORT:-8088}/api/auth/login
```

## Notas operativas

- El body máximo es `CLIENT_MAX_BODY_SIZE` (`10m`).
- Las llamadas internas entre microservicios no pasan por el gateway.
- Con Consul caído el gateway sigue ruteando: los destinos salen del DNS de Docker.
- Consul UI: `http://127.0.0.1:8500/ui`.
