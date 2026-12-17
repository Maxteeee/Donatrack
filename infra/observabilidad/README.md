# Alta de usuarios: logs, métricas y traza completa

Abrir [Alta de usuarios en Grafana](http://localhost:3000/d/donatrack-alta-usuarios). El dashboard principal también tiene un enlace. Los registros públicos de personas, organizaciones y entidades, y las altas manuales de donantes del administrador, agrupan toda la solicitud en `usuarios.alta.registro`.

## Persistencia local

El volumen Docker `observabilidad-data`, montado en `/data`, conserva los datos de Grafana, Prometheus, Loki y Tempo al reiniciar o recrear el contenedor. Los dashboards y las fuentes de datos siguen provisionándose desde los archivos del repositorio.

La primera aplicación de esta configuración empieza con un historial vacío: no migra los datos del contenedor anterior. Para aplicar cambios o recrear solo observabilidad conservando los datos nuevos:

```powershell
docker compose config --quiet
docker compose up -d --no-deps --force-recreate observabilidad
```

`docker compose down` conserva los volúmenes. **`docker compose down -v` elimina los volúmenes del proyecto**, incluido el historial de observabilidad y los datos de las bases. El volumen es local y no incluye backups automáticos. Las políticas de retención actuales siguen vigentes: persistir entre recreaciones no implica guardar el historial indefinidamente.

## Ver el recorrido

1. Crear un usuario desde el frontend y esperar 10–20 segundos por la exportación.
2. En **Explore → Tempo**, ejecutar `{ name = "usuarios.alta.registro" }` y abrir un resultado.
3. Expandir las etapas para ver duración, llamadas HTTP, SQL y resultado. Copiar el trace ID al dashboard para reunir los logs de los servicios. Desde un log, **Ver traza** vuelve a Tempo.

El alta de un donante muestra `crear_cuenta` → `persistir_cuenta` en autenticación → `crear_perfil` en donaciones (geocodificación y `persistir_perfil`) → `sincronizar_contacto` en notificaciones → `crear_incentivos` / `persistir_incentivos` → `activar_cuenta`. Las entidades no requieren incentivos. Ante un fallo aparecen `compensar_cuenta` y/o `compensar_perfil` según la compensación existente.

Para buscar errores: `{ name = "usuarios.alta.registro" && span.alta.resultado = "error" }`. Para una cuenta concreta: `{ span.usuario.id = 123 }`. El ID interno está en la traza de creación de la cuenta, nunca en las etiquetas de métricas.

## Métricas

| Nombre en Prometheus | Uso |
| --- | --- |
| `usuarios_alta_total` | Altas manuales procesadas por `tipo`, `origen` y `resultado`. |
| `usuarios_alta_duracion_seconds` | Histograma de duración total; mismas etiquetas. |
| `usuarios_alta_etapa_duracion_seconds` | Duración y cantidad (`_count`) por `etapa`, `tipo` y `resultado`. El servicio se identifica por `service_name`. |

El dashboard muestra cantidades acumuladas por proceso, duración promedio total y por etapa, y etapas rechazadas/fallidas. Tipo y origen filtran el alta completa; los paneles de etapas reúnen todos los tipos.

Los resultados son `exito`, `rechazado` y `error`. Los formularios inválidos y conflictos de negocio cuentan como rechazo. Una integración fallida cuenta como error aunque el frontend devuelva el formulario con HTTP 200. El éxito global requiere completar el alta y la activación. Las etapas transaccionales esperan el commit; un rollback no anuncia éxito.

Un error de sincronización de contacto que el sistema permite recuperar queda marcado en esa etapa sin convertir una cuenta activa en un alta fallida. Las compensaciones tienen su propio estado. Los cambios son de observabilidad y conservan las reglas existentes.

## Logs y validación

Los hitos son `Cuenta creada`, `Cuenta activada`, `Donante registrado` / `Entidad beneficiaria registrada`, `Perfil de incentivos creado` y `Alta de usuario completada`. El fallo global se registra como `Alta de usuario fallida`; las validaciones esperables quedan en DEBUG. Todos comparten el trace ID.

Para comprobar un alta ya realizada, buscar su trace ID en **Explore → Tempo** y en **Explore → Loki**.

La instrumentación usa el SDK instalado por el agente, sin otro collector ni exporter. Sin agente no exporta. No agrega formularios, correos, documentos, contraseñas ni tokens a la telemetría manual. No hay IDs de usuario en las métricas. Las consultas y renovaciones de sesión no cuentan como altas. CSV conserva la observabilidad por lotes y no se contabiliza como formulario manual.

Referencia: [extender el agente con la API de OpenTelemetry](https://opentelemetry.io/docs/zero-code/java/agent/api/).
