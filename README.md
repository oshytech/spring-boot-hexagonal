# Spring Boot hexagonal, versión gratuita

Un servicio Spring Boot 4.2 pequeño con arquitectura hexagonal (puertos y adaptadores) en un solo módulo de Gradle. Sirve para ver la estructura funcionando y como punto de partida de un servicio sencillo: un dominio de pedidos con reglas de negocio, una API REST, un repositorio en memoria y tests que vigilan que las capas no se mezclen.

No necesita base de datos ni Docker.

## Requisitos

- JDK 21.
- `curl` para probar la API.

No hace falta instalar Gradle: el proyecto trae su wrapper.

## Arranque

```bash
./gradlew bootRun
```

La aplicación queda en el puerto 8080. Si lo tienes ocupado, usa otro:

```bash
SERVER_PORT=8081 ./gradlew bootRun
```

Para ejecutar los tests:

```bash
./gradlew build
```

## Recorrido de la API

Con la aplicación arrancada, ejecuta los bloques en orden en la misma terminal. No hace falta `jq`.

```bash
BASE_URL="${BASE_URL:-http://localhost:8080}"
```

**1. Crea un pedido.** Nace vacío, en estado `DRAFT` y con la divisa fijada. El segundo comando guarda su identificador para los siguientes.

```bash
RESPONSE=$(curl -s -X POST "$BASE_URL/api/v1/orders" \
  -H 'Content-Type: application/json' \
  -d '{"customerId":"3f2b8c1e-5d47-4a8e-9c61-2b7f0e4d9a10","currency":"EUR"}')
ORDER_ID=$(echo "$RESPONSE" | sed -E 's/.*"id":"([^"]+)".*/\1/')
echo "$RESPONSE"
```

```json
{"id":"62eccdca-1a80-47f7-8e1f-b8159493405d","customerId":"3f2b8c1e-5d47-4a8e-9c61-2b7f0e4d9a10","status":"DRAFT","currency":"EUR","lines":[],"total":0.00,"createdAt":"2026-12-07T17:51:57.141Z"}
```

**2. Añade una línea.** El precio no viaja en la petición: lo pone el catálogo. Los productos de ejemplo son `KB-001`, `MS-002` y `HD-003`.

```bash
curl -s -X POST "$BASE_URL/api/v1/orders/$ORDER_ID/lines" \
  -H 'Content-Type: application/json' \
  -d '{"sku":"KB-001","quantity":2}'
```

```json
{"id":"62eccdca-1a80-47f7-8e1f-b8159493405d","customerId":"3f2b8c1e-5d47-4a8e-9c61-2b7f0e4d9a10","status":"DRAFT","currency":"EUR","lines":[{"sku":"KB-001","quantity":2,"unitPrice":49.90,"subtotal":99.80}],"total":99.80,"createdAt":"2026-12-07T17:51:57.141Z"}
```

**3. Confirma el pedido.**

```bash
curl -s -X POST "$BASE_URL/api/v1/orders/$ORDER_ID/confirm"
```

```json
{"id":"62eccdca-1a80-47f7-8e1f-b8159493405d","customerId":"3f2b8c1e-5d47-4a8e-9c61-2b7f0e4d9a10","status":"CONFIRMED","currency":"EUR","lines":[{"sku":"KB-001","quantity":2,"unitPrice":49.90,"subtotal":99.80}],"total":99.80,"createdAt":"2026-12-07T17:51:57.141Z"}
```

**4. Consúltalo.**

```bash
curl -s "$BASE_URL/api/v1/orders/$ORDER_ID"
```

La respuesta es la misma del paso anterior.

**5. Provoca un error.** Un pedido confirmado ya no admite líneas. La respuesta es un Problem Details (RFC 9457) con código 409:

```bash
curl -s -i -X POST "$BASE_URL/api/v1/orders/$ORDER_ID/lines" \
  -H 'Content-Type: application/json' \
  -d '{"sku":"MS-002","quantity":1}'
```

```text
HTTP/1.1 409
Content-Type: application/problem+json
Transfer-Encoding: chunked
Date: Mon, 07 Dec 2026 17:51:57 GMT

{"detail":"Order 62eccdca-1a80-47f7-8e1f-b8159493405d cannot add a line because it is CONFIRMED","status":409,"title":"Conflict","code":"invalid-order-state"}
```

Los errores que devuelve la API:

| Situación | HTTP | `code` |
|---|---|---|
| El pedido no existe | 404 | `order-not-found` |
| El pedido ya está confirmado, o se intenta confirmar vacío | 409 | `invalid-order-state`, `empty-order` |
| El producto no está en el catálogo, la cantidad no está entre 1 y 1000 o el precio está en otra divisa | 422 | `product-not-found`, `invalid-quantity`, `currency-mismatch` |
| Falta un campo obligatorio o tiene un formato incorrecto | 400 | `validation-failed`, con el detalle por campo en `errors` |
| El JSON no se puede leer, por ejemplo por una divisa que no existe | 400 | sin `code` |

## Estructura

```text
src/main/java/com/example/orders/
├── OrdersApplication.java          arranque
├── UseCaseConfiguration.java       construye los casos de uso y los registra como beans
├── domain/                         reglas de negocio. Solo JDK
│   ├── model/                      Order, OrderLine, Money, Sku, OrderId, CustomerId
│   └── exception/                  errores de negocio, en una jerarquía sellada
├── application/                    casos de uso. Depende solo de domain
│   ├── port/in/                    lo que el servicio sabe hacer: CreateOrderUseCase...
│   ├── port/out/                   lo que necesita de fuera: OrderRepository, ProductCatalog
│   └── service/                    implementación de los casos de uso, sin anotaciones
└── infrastructure/
    └── adapter/
        ├── in/rest/                controlador, DTO y traducción de errores a HTTP
        └── out/memory/             repositorio y catálogo en memoria
```

La regla es que las dependencias apuntan hacia dentro: `infrastructure` conoce a `application` y a `domain`, `application` conoce a `domain`, y `domain` no conoce a nadie.

- Un **puerto de entrada** es una interfaz que describe una operación del servicio. El controlador depende de ella, no de la clase que la implementa.
- Un **puerto de salida** es una interfaz que describe algo que el servicio necesita. El repositorio en memoria la implementa; el caso de uso no sabe dónde se guardan los pedidos.
- Las **reglas de negocio** están en el agregado `Order`: la divisa se fija al crear el pedido, solo un borrador admite líneas, las unidades de un producto repetido se suman a su línea, la cantidad va de 1 a 1000 y un pedido vacío no se confirma.

Cambiar el repositorio en memoria por una base de datos es escribir otra clase que implemente `OrderRepository`. Ni el dominio ni los casos de uso cambian.

## Tests

| Clase | Qué comprueba |
|---|---|
| `OrderTest`, `MoneyTest` | Las reglas del dominio, sin Spring |
| `OrderControllerTest` | El adaptador REST con el slice web (`@WebMvcTest`): respuestas, validación y errores |
| `OrdersApplicationTest` | Que la aplicación arranca y el flujo completo funciona con el cableado real |
| `ArchitectureTest` | Las reglas de arquitectura, con ArchUnit |

En un proyecto de un solo módulo todas las librerías están en el mismo classpath y el compilador no impide que el dominio importe Spring. Lo impide `ArchitectureTest`, que hace fallar la build si:

- `domain` depende de algo que no sea el JDK;
- `application` depende de algo que no sea `domain` o el JDK;
- un adaptador usa clases de otro adaptador;
- un adaptador usa un servicio de aplicación en lugar de un puerto.

## Lo que esta versión no tiene

Los pedidos se guardan en memoria y se pierden al parar la aplicación. No hay transacciones ni control de concurrencia: si dos peticiones modifican el mismo pedido a la vez, gana la última. No hay autenticación.

## Licencia

MIT. Consulta [LICENSE](LICENSE). Firmado: OshyTech.

## Versión completa

La versión completa es el mismo servicio preparado para producción.

| | Esta versión | Versión completa |
|---|---|---|
| Estructura | Un módulo, capas por paquetes | Cuatro módulos de Gradle: un import prohibido no compila |
| Casos de uso | Crear, añadir línea, confirmar y consultar | Además quitar línea, cancelar y listar con paginación |
| Dominio | Agregado, objetos de valor y excepciones | Además eventos de dominio |
| Persistencia | En memoria | PostgreSQL con JPA, migraciones de Flyway y bloqueo optimista |
| Transacciones | No hay | Por caso de uso, sin anotaciones de Spring en la capa de aplicación |
| API | REST con Problem Details | Además OpenAPI con springdoc |
| Tests | Dominio, slice web y 4 reglas de ArchUnit | Además casos de uso, persistencia y extremo a extremo con Testcontainers, y 16 reglas de ArchUnit |
| Build | Gradle con el BOM de Spring Boot | Catálogo de versiones, plugins de convención, Spotless y cobertura mínima con JaCoCo |
| Operación | No incluida | Actuator, logs estructurados, `Dockerfile`, Docker Compose y GitHub Actions |
| Documentación | Este README | Arquitectura, guía para añadir un caso de uso y siete ADR |
| Agentes de código | `AGENTS.md` | `AGENTS.md`, `CLAUDE.md`, permisos de Claude Code y dos skills |
| Renombrar el proyecto | A mano | Script con modo de simulación |

Cuesta 5 $ y está en [oshy.tech/tienda/spring-boot-hexagonal](https://oshy.tech/tienda/spring-boot-hexagonal).
