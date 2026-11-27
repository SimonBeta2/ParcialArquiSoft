# 🌦️ Clima API — Parcial Práctico de Arquitectura de Software (Equipo 1)

API RESTful para **consultar** (GET) y **registrar** (POST) el clima de una ciudad. Incluye:

| Requisito del enunciado | Cómo se cumple |
|---|---|
| GET clima por país y ciudad | `GET /api/{v}/clima?pais=Colombia&ciudad=Medellín&page=0&size=5` |
| POST para registrar clima | `POST /api/{v}/clima` (crea la ciudad si no existe) |
| BD relacional, entidades Clima y Ciudad | PostgreSQL 16 + JPA/Hibernate, relación **Ciudad 1 — N Clima** |
| Documentación OpenAPI / Swagger | springdoc → `http://localhost:8080/swagger-ui.html` (grupos v1 y v2) |
| Respuestas en JSON | HAL+JSON (`application/hal+json`); errores en `application/problem+json` (RFC 7807) |
| Versionamiento por URI | `/api/v1/...` y `/api/v2/...` (con diferencias reales entre versiones) |
| HATEOAS | Spring HATEOAS: `_links` en cada recurso, en las colecciones y en las raíces `/api/v1`, `/api/v2` |
| Códigos de estado HTTP | 200, 201 (+`Location`), 400, 404, 405, 409, 415, 422, 500 |
| Contenedores Docker | `docker compose up -d --build` levanta los 10 contenedores |
| Observabilidad completa | **Métricas** Prometheus + Grafana, **logs** Loki, **trazas** Zipkin, **alertas** Prometheus, exporters de Redis y PostgreSQL |
| Cache local con Redis | `@Cacheable` en las consultas (TTL 5 min / 30 min), `@CacheEvict` en cada POST |
| Paginación | `page` / `size` + links `first`, `prev`, `self`, `next`, `last` y bloque `page` |
| Frontend (opcional) | React 18 + Vite servido por Nginx → `http://localhost:3000` |

---

## 1. Cómo ejecutarlo

Requisitos: Docker Desktop (Compose v2). No hace falta tener Java ni Node instalados.

```bash
git clone <url-del-repo>
cd parcial-clima
docker compose up -d --build
```

La primera vez la API carga datos de ejemplo: 6 ciudades (Medellín, Bogotá, Cartagena, Lima, Madrid y Buenos Aires) con 12 mediciones cada una.

| Servicio | URL | Credenciales |
|---|---|---|
| Frontend React | http://localhost:3000 | — |
| Diagrama C4 interactivo | http://localhost:3000/arquitectura.html | — |
| API REST | http://localhost:8080/api/v1 · http://localhost:8080/api/v2 | — |
| Swagger UI | http://localhost:8080/swagger-ui.html | — |
| Grafana (dashboard "Clima API - Observabilidad") | http://localhost:3001 | admin / admin |
| Prometheus (targets y alertas) | http://localhost:9090 | — |
| Zipkin (trazas distribuidas) | http://localhost:9411 | — |
| Actuator / métricas | http://localhost:8080/actuator/health · `/actuator/prometheus` | — |

Para apagar todo: `docker compose down` (agrega `-v` para borrar también los datos de PostgreSQL).

### Pruebas

```bash
# Pruebas unitarias / de controlador (MockMvc, 11 casos)
cd backend && ./mvnw test

# Pruebas de integración contra el stack levantado (curl, 25 casos)
bash pruebas/pruebas.sh
```

También está la colección de Postman: [`pruebas/Clima-API.postman_collection.json`](pruebas/Clima-API.postman_collection.json).

---

## 2. Diseño del API

### Endpoints

| Método | URI | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/v1` · `/api/v2` | Raíz navegable (HATEOAS) | 200 |
| GET | `/api/{v}/clima?pais=&ciudad=&page=&size=` | Historial paginado del clima de una ciudad (más reciente primero) | 200, 400, 404 |
| GET | `/api/{v}/clima/{id}` | Un registro de clima | 200, 404 |
| POST | `/api/{v}/clima` | Registrar clima | 201, 400, 409, 415, 422 |
| GET | `/api/v1/ciudades?pais=&page=&size=` | Catálogo paginado de ciudades | 200 |
| GET | `/api/v1/ciudades/{id}` | Una ciudad | 200, 404 |

La búsqueda no distingue mayúsculas, tildes ni espacios extra: `pais=colombia&ciudad=medellin` encuentra "Medellín, Colombia".

### Campos propuestos para el POST

| Campo | Tipo | Validación | v1 | v2 |
|---|---|---|---|---|
| `pais`, `ciudad` | texto | obligatorios, máx. 100 | ✔ | ✔ |
| `codigoPais` | texto ISO (CO, PE…) | 2–3 caracteres | opcional | **obligatorio** |
| `latitud`, `longitud` | decimal | −90..90 / −180..180 | opcional | **obligatorio** |
| `temperatura` | °C | obligatorio, −90..60 | ✔ | ✔ |
| `sensacionTermica`, `temperaturaMin`, `temperaturaMax` | °C | min ≤ max (si no, **422**) | ✔ | ✔ |
| `humedad` | % | obligatorio, 0..100 | ✔ | ✔ |
| `presion` | hPa | 850..1100 | ✔ | ✔ |
| `velocidadViento` | km/h | ≥ 0 | ✔ | ✔ |
| `direccionViento` | grados | 0..360 | ✔ | ✔ |
| `nubosidad` | % | 0..100 | ✔ | ✔ |
| `visibilidad` | km | ≥ 0 | ✔ | ✔ |
| `descripcion` | texto | obligatorio, máx. 150 | ✔ | ✔ |
| `fechaMedicion` | fecha-hora ISO | pasada o presente (por defecto, ahora) | ✔ | ✔ |
| `indiceUv` | 0..20 | — | ✗ | ✔ |
| `probabilidadLluvia` | % | 0..100 | ✗ | ✔ |

Si ya existe una medición de esa ciudad en la misma `fechaMedicion`, responde **409 Conflict**.

### Diferencias entre v1 y v2 (versionamiento por URI)

* **v1**: representación plana (`temperatura: 24.5`, `ciudad: "Medellín"`).
* **v2**: representación estructurada. Trae la ciudad anidada con coordenadas, la temperatura en °C y °F, el viento con su dirección cardinal (N, NE…), el índice UV con su nivel (Bajo…Extremo) y la probabilidad de lluvia. En el POST, el código de país y las coordenadas pasan a ser obligatorios.
* Las dos versiones comparten el servicio y la base de datos (`ClimaService` recibe la interfaz `DatosClima`), así la v1 sigue funcionando sin cambios para los clientes existentes.

### Ejemplo de respuesta (GET v1, HATEOAS + paginación)

```json
{
  "_embedded": {
    "climas": [
      {
        "id": 12,
        "ciudad": "Medellín",
        "pais": "Colombia",
        "temperatura": 23.0,
        "humedad": 70,
        "descripcion": "Parcialmente nublado",
        "fechaMedicion": "2026-11-27T10:00:00",
        "_links": {
          "self": { "href": "http://localhost:8080/api/v1/clima/12" },
          "ciudad": { "href": "http://localhost:8080/api/v1/ciudades/1" },
          "historial-ciudad": { "href": "http://localhost:8080/api/v1/clima?pais=Colombia&ciudad=Medell%C3%ADn&page=0&size=5" },
          "registrar-clima": { "href": "http://localhost:8080/api/v1/clima" },
          "version-v2": { "href": "http://localhost:8080/api/v2/clima/12" }
        }
      }
    ]
  },
  "_links": {
    "first": { "href": "...page=0&size=5" },
    "self":  { "href": "...page=0&size=5" },
    "next":  { "href": "...page=1&size=5" },
    "last":  { "href": "...page=2&size=5" },
    "registrar-clima": { "href": "http://localhost:8080/api/v1/clima" },
    "ciudades": { "href": "http://localhost:8080/api/v1/ciudades?page=0&size=10" },
    "version-v2": { "href": "http://localhost:8080/api/v2/clima?pais=Colombia&ciudad=Medell%C3%ADn&page=0&size=5" }
  },
  "page": { "size": 5, "totalElements": 12, "totalPages": 3, "number": 0 }
}
```

### Ejemplo de error (RFC 7807)

```json
{
  "type": "https://clima-api.udea.edu.co/errores/validacion",
  "title": "Datos inválidos",
  "status": 400,
  "detail": "La petición tiene campos inválidos",
  "instance": "/api/v1/clima",
  "errores": { "humedad": "debe ser menor que o igual a 100", "pais": "no debe estar vacío" },
  "timestamp": "2026-11-27T10:15:00-05:00"
}
```

---

## 3. Arquitectura

> **Diagrama C4 interactivo (4 niveles con zoom):** con el sistema levantado, abrir
> <http://localhost:3000/arquitectura.html> (o el archivo [`frontend/public/arquitectura.html`](frontend/public/arquitectura.html)
> directamente en el navegador). Se empieza en el **Contexto**; al hacer clic en el elemento resaltado se acerca a
> **Contenedores** (verde), luego a **Componentes** de la API (amarillo) y por último al **Código** de `ClimaService`
> (rojo). «Ver los 4 niveles» muestra todo junto. `python pruebas/verificar-diagrama.py` comprueba que ninguna caja
> se solape y que ninguna línea se cruce con otra.

### 3.1 C4 — Nivel 1: Contexto

```mermaid
flowchart TB
  usuario["👤 <b>Usuario / Cliente API</b><br/>[Persona]<br/>Consulta y registra el clima de ciudades"]:::persona
  ops["👤 <b>Operador / DevOps</b><br/>[Persona]<br/>Monitorea la salud del sistema"]:::persona
  clima["<b>Sistema Clima API</b><br/>[Sistema de software]<br/>API RESTful versionada con HATEOAS,<br/>cache Redis y observabilidad"]:::sistema
  usuario -->|"Consulta y registra clima<br/>[HTTP / JSON HAL]"| clima
  ops -->|"Revisa métricas, logs y trazas<br/>[HTTP]"| clima
  classDef persona fill:#08427b,color:#fff,stroke:#052e56
  classDef sistema fill:#1168bd,color:#fff,stroke:#0b4884
```

### 3.2 C4 — Nivel 2: Contenedores

```mermaid
flowchart LR
  user([👤 Usuario]):::persona
  ops([👤 Operador]):::persona

  subgraph sistema[Sistema Clima API - Docker Compose]
    direction LR
    fe["<b>Frontend</b><br/>React 18 + Vite<br/>Nginx :3000"]
    api["<b>Clima API</b><br/>Spring Boot 3.5 / Java 17<br/>REST + HATEOAS :8080"]
    db[("<b>PostgreSQL 16</b><br/>ciudades, climas")]
    cache[("<b>Redis 7</b><br/>cache local")]

    subgraph obs[Observabilidad]
      prom["<b>Prometheus</b><br/>métricas + alertas :9090"]
      graf["<b>Grafana</b><br/>dashboards :3001"]
      loki["<b>Loki</b><br/>logs :3100"]
      zip["<b>Zipkin</b><br/>trazas :9411"]
      rexp["redis-exporter"]
      pexp["postgres-exporter"]
    end
  end

  user -->|HTTP| fe
  user -->|HTTP JSON/HAL| api
  fe -->|"proxy /api"| api
  api -->|JDBC / JPA| db
  api -->|"RESP (@Cacheable)"| cache
  api -->|push logs| loki
  api -->|spans| zip
  prom -->|"scrape /actuator/prometheus"| api
  prom --> rexp --> cache
  prom --> pexp --> db
  graf --> prom
  graf --> loki
  graf --> zip
  ops --> graf

  classDef persona fill:#08427b,color:#fff,stroke:#052e56
```

### 3.3 C4 — Nivel 3: Componentes de la API (vista en capas)

```mermaid
flowchart TB
  subgraph api[Clima API - Spring Boot]
    direction TB
    subgraph web[Capa de presentación - controladores versionados]
      raiz[RaizController<br/>/api/v1, /api/v2]
      c1[ClimaControllerV1<br/>/api/v1/clima]
      c2[ClimaControllerV2<br/>/api/v2/clima]
      cc[CiudadControllerV1<br/>/api/v1/ciudades]
      geh[GlobalExceptionHandler<br/>ProblemDetail RFC 7807]
    end
    subgraph hateoas[HATEOAS]
      a1[ClimaAssemblerV1]
      a2[ClimaAssemblerV2]
      ac[CiudadAssembler]
      pra[PagedResourcesAssembler]
    end
    subgraph negocio[Capa de negocio]
      svc[ClimaService<br/>@Cacheable / @CacheEvict<br/>contador Micrometer]
    end
    subgraph datos[Capa de persistencia]
      rc[CiudadRepository]
      rcl[ClimaRepository]
      ent[Entidades JPA<br/>Ciudad 1..N Clima]
    end
    subgraph transversal[Transversal]
      cfg[CacheConfig - Redis + tolerancia a fallos]
      oapi[OpenApiConfig - Swagger v1/v2]
      act[Actuator + Micrometer<br/>Prometheus, Brave/Zipkin, Loki4j]
    end
  end
  c1 & c2 & cc --> svc
  c1 --> a1 & pra
  c2 --> a2 & pra
  cc --> ac & pra
  svc --> rc & rcl --> ent
  svc -.cache.-> redis[(Redis)]
  ent --> pg[(PostgreSQL)]
```

### 3.4 Modelo de datos

```mermaid
erDiagram
  CIUDADES ||--o{ CLIMAS : "tiene"
  CIUDADES {
    bigint id PK
    varchar nombre
    varchar pais
    varchar codigo_pais
    double latitud
    double longitud
    varchar nombre_normalizado "UK con pais_normalizado"
    varchar pais_normalizado
    timestamp fecha_creacion
  }
  CLIMAS {
    bigint id PK
    bigint ciudad_id FK
    double temperatura
    double sensacion_termica
    double temperatura_min
    double temperatura_max
    int humedad
    double presion
    double velocidad_viento
    int direccion_viento
    int nubosidad
    double visibilidad
    double indice_uv "v2"
    int probabilidad_lluvia "v2"
    varchar descripcion
    timestamp fecha_medicion "UK con ciudad_id"
    timestamp fecha_registro
  }
```

### 3.5 Diagrama de despliegue (UML)

```mermaid
flowchart TB
  subgraph host["«device» Equipo anfitrión (Windows / Linux / macOS)"]
    subgraph docker["«execution environment» Docker Engine"]
      subgraph nb["«network» backend"]
        n1["«container» clima-frontend<br/>nginx:1.27-alpine<br/>puerto 3000→80"]
        n2["«container» clima-api<br/>eclipse-temurin:17-jre<br/>puerto 8080"]
        n3["«container» clima-postgres<br/>postgres:16-alpine<br/>puerto 5432<br/>«volume» pgdata"]
        n4["«container» clima-redis<br/>redis:7-alpine<br/>puerto 6379"]
      end
      subgraph no["«network» observabilidad"]
        o1["«container» clima-prometheus<br/>prom/prometheus:v2.53.0 :9090"]
        o2["«container» clima-grafana<br/>grafana/grafana:11.1.0 :3001"]
        o3["«container» clima-loki<br/>grafana/loki:3.0.0 :3100"]
        o4["«container» clima-zipkin<br/>openzipkin/zipkin:3 :9411"]
        o5["«container» redis-exporter :9121"]
        o6["«container» postgres-exporter :9187"]
      end
    end
  end
  browser["«device» Navegador / Postman"] -->|HTTP :3000 / :8080| n1 & n2
  n1 --> n2
  n2 --> n3 & n4
  n2 --> o3 & o4
  o1 --> n2 & o5 & o6
  o5 --> n4
  o6 --> n3
  o2 --> o1 & o3 & o4
```

### 3.6 Secuencia: consulta con cache

```mermaid
sequenceDiagram
  autonumber
  actor C as Cliente
  participant A as ClimaControllerV1
  participant S as ClimaService
  participant R as Redis
  participant P as PostgreSQL
  C->>A: GET /api/v1/clima?pais=Colombia&ciudad=Medellín
  A->>S: buscarPorCiudad(pais, ciudad, page, size)
  S->>R: GET clima-api::clima-ciudad::colombia|medellin|0|5
  alt Cache HIT
    R-->>S: PaginaClima
  else Cache MISS
    R-->>S: (vacío)
    S->>P: SELECT ... WHERE ciudad_id=? ORDER BY fecha_medicion DESC LIMIT 5
    P-->>S: filas
    S->>R: SET (TTL 5 min)
  end
  S-->>A: PaginaClima
  A-->>C: 200 OK HAL+JSON con _links y page
  Note over C,P: Un POST /api/v1/clima ejecuta @CacheEvict(allEntries) en clima-ciudad
```

---

## 4. Decisiones de arquitectura

1. **Arquitectura en capas** (controlador → servicio → repositorio) dentro de un monolito modular. Es suficiente para el alcance y fácil de desplegar en contenedores.
2. **Versionamiento por URI** con controladores separados por paquete (`controller.v1`, `controller.v2`) y un modelo interno común (`ClimaDto`). Cada versión tiene su propio contrato de entrada (`ClimaRequestV1`/`V2`) y de salida (`ClimaV1`/`V2`).
3. **HATEOAS con HAL**: el cliente solo necesita conocer `/api/v1` y desde ahí navega. La paginación se expresa con links (`first/prev/next/last`). Los links respetan el host del proxy (`X-Forwarded-*`), así funcionan igual por Nginx (`:3000`) o directo (`:8080`).
4. **Cache-aside con Redis**: la consulta por ciudad se guarda con una llave normalizada (`pais|ciudad|page|size`) y cada POST la invalida. Si Redis falla, un `CacheErrorHandler` registra la advertencia y la API sigue respondiendo desde PostgreSQL (degradación elegante).
5. **Errores estandarizados** con `ProblemDetail` (RFC 7807).
6. **Observabilidad de los tres pilares**: métricas (Micrometer → Prometheus → Grafana, con histogramas de latencia, hit ratio de cache y un contador de negocio `clima_registros_creados_total`), logs (Logback → Loki, con `traceId`) y trazas (Micrometer Tracing/Brave → Zipkin). Además hay alertas en Prometheus (API caída, 5xx, p95 > 500 ms, Redis caído).

## 5. Evidencias de ejecución

Todas están en [`docs/evidencias/`](docs/evidencias):

| # | Evidencia | Archivo |
|---|---|---|
| 1 | Contenedores en ejecución (`docker compose ps`) | `01-docker-compose-ps.txt` |
| 2 | Pruebas unitarias MockMvc: 11/11 OK | `02-pruebas-unitarias.txt` |
| 3 | Pruebas de integración con curl: 25/25 OK | `03-pruebas-integracion.txt` |
| 4–6 | Respuestas HATEOAS: raíz, GET v1 y v2 paginados | `04..06-*.json` |
| 7 | POST v2 → `201 Created` + header `Location` | `07-post-clima-v2-201.txt` |
| 8–9 | Errores `404` y `400` (RFC 7807) | `08-get-404.txt`, `09-post-400.txt` |
| 10 | Llaves de la cache en Redis | `10-redis-llaves.txt` |
| 11 | Logs: *CACHE MISS* solo en la primera consulta | `11-logs-api.txt` |

**Frontend (React) navegando con los links HATEOAS**

![Frontend](docs/evidencias/12-frontend.png)

**Swagger / OpenAPI (grupos v1 y v2)**

![Swagger](docs/evidencias/13-swagger-v1.png)

**Dashboard de Grafana: estado, RED, cache Redis, JVM, negocio y logs de Loki**

![Grafana](docs/evidencias/14-grafana-dashboard.png)

**Prometheus: targets y reglas de alerta**

![Targets](docs/evidencias/15-prometheus-targets.png)
![Alertas](docs/evidencias/16-prometheus-alertas.png)

**Zipkin: trazas distribuidas**

![Zipkin](docs/evidencias/17-zipkin.png)

## 6. Estructura del repositorio

```
parcial-clima/
├── docker-compose.yml
├── backend/                 # Spring Boot (Java 17)
│   ├── Dockerfile           # multi-stage Maven → JRE alpine
│   └── src/main/java/com/udea/clima/
│       ├── controller/{v1,v2}/   # controladores versionados
│       ├── hateoas/              # assemblers de links
│       ├── service/              # lógica + cache
│       ├── repository/ model/ dto/ exception/ config/ util/
├── frontend/                # React + Vite + Nginx
├── observability/
│   ├── prometheus/          # scrape + reglas de alerta
│   └── grafana/             # datasources y dashboard aprovisionados
├── pruebas/                 # script curl + colección Postman
└── docs/evidencias/         # capturas de ejecución
```
