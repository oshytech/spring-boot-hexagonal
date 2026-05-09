# orders-service-lite

Servicio Spring Boot 4.2 con arquitectura hexagonal en un solo módulo: Java 21, Gradle con Kotlin DSL, sin base de datos. El dominio de ejemplo son pedidos. El paquete base es `com.example.orders`.

## Mapa

| Paquete | Contenido | Puede depender de |
|---|---|---|
| `domain` | Agregado `Order`, objetos de valor y excepciones de negocio. Java puro | Nada |
| `application` | Puertos de entrada (`port.in`), puertos de salida (`port.out`) y servicios (`service`). Sin Spring | `domain` |
| `infrastructure.adapter.in.rest` | Controlador, DTO y `RestExceptionHandler` | `application.port.in`, `domain` |
| `infrastructure.adapter.out.memory` | Repositorio y catálogo en memoria | `application.port.out`, `domain` |
| Raíz (`com.example.orders`) | `OrdersApplication` y `UseCaseConfiguration`, que construye los casos de uso | Todos |

Todo el código está en `src/main/java/com/example/orders/` y los tests en `src/test/java/com/example/orders/`.

## Comandos

```bash
./gradlew build                              # compila y ejecuta todos los tests
./gradlew test --tests '*ArchitectureTest'   # solo las reglas de arquitectura
./gradlew bootRun                            # arranca la aplicación en el puerto 8080
```

## Pruebas

- Los tests del dominio (`OrderTest`, `MoneyTest`) no arrancan Spring. Una regla de negocio nueva lleva ahí su test.
- `OrderControllerTest` prueba el controlador y la traducción de errores a HTTP.
- `ArchitectureTest` comprueba las reglas de dependencias en cada build.

## Reglas

- Las dependencias apuntan hacia dentro. `domain` y `application` no importan nada de Spring ni de Jakarta, solo el JDK. Como todo está en un módulo, el compilador no lo impide: lo comprueba `ArchitectureTest`.
- Un adaptador no importa clases de otro adaptador ni de `application.service`. Usa los puertos.
- Las reglas de negocio van en el agregado. Un servicio de aplicación carga, llama al dominio y guarda.
- Los servicios de aplicación no llevan anotaciones. Se registran como beans en `UseCaseConfiguration`.
- Los casos de uso devuelven `OrderView`, no el agregado. El controlador devuelve `OrderResponse`.
- Una excepción de negocio nueva extiende `DomainException`, se añade a su lista `permits` y al `switch` de `RestExceptionHandler`. Sin lo segundo no compila.
- Código, identificadores y nombres de test en inglés. Los nombres de test describen el comportamiento en `snake_case`.

## Añadir un caso de uso

1. Regla nueva, si hace falta, en el agregado `Order` (paquete `domain.model`), con su test en `OrderTest`.
2. Interfaz `<Verbo><Sustantivo>UseCase` en el paquete `application.port.in`.
3. Clase `<Verbo><Sustantivo>Service` en el paquete `application.service` que la implementa.
4. Bean en `UseCaseConfiguration`.
5. Método en `OrderController`, bean en la configuración interna de `OrderControllerTest` y test del endpoint.
6. `./gradlew build`.

## Límites

- No pongas `@Service`, `@Component` ni `@Autowired` en `domain` o `application`.
- No llames al repositorio desde el controlador.
- No relajes una regla de `ArchitectureTest` para que pase la build. Corrige la dependencia.
