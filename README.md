<div align="center">

# Sarura Backend

**Server-side platform for Sarura — crop-disease detection and an agri-marketplace for farmers and buyers in Rwanda / East Africa.**

9 Spring Boot microservices + 1 Django AI service, behind a single API gateway.

[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2024.0.0-brightgreen?logo=spring)](https://spring.io/projects/spring-cloud)
[![Django](https://img.shields.io/badge/Django-5.1-092E20?logo=django)](https://www.djangoproject.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Services](#services)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Key Features](#key-features)
- [API Overview](#api-overview)
- [Auth Model](#auth-model)
- [Getting Started](#getting-started)
- [Development Workflow](#development-workflow)
- [Data & Domain Notes](#data--domain-notes)
- [Security Notes](#security-notes)
- [Known Limitations](#known-limitations)
- [Contributing](#contributing)
- [License](#license)

## Overview

Sarura is a platform connecting smallholder farmers with plant-disease diagnosis
and a B2B produce marketplace. This repository is the entire server side of that
system: a set of independently deployable Spring Boot services fronted by a
gateway, plus a Django service that performs the actual disease diagnosis.

A farmer photographs a diseased crop in the mobile app; the image is uploaded,
handed off for diagnosis, and the result (plus a treatment/prevention
recommendation from a locally curated knowledge base) is pushed back to the
farmer as an in-app notification. Separately, farmers can walk and record a
field's GPS boundary, track farm activities, and industry buyers can post
requirements against a marketplace of produce listings.

Diagnosis itself is, by design, mostly **not** a locally trained model — the
default path calls the third-party [Plant.id](https://web.plant.id/) API. A
locally fine-tuned MobileNetV2 model exists as an opt-in, config-gated
alternative (see [Key Features](#key-features)), because its measured accuracy
on its own taxonomy is not yet good enough to be the default for a
farmer-facing diagnosis.

## Architecture

Every Spring service registers with Eureka and pulls its configuration from
Config Server at boot. `ai_detection_service` is the one deliberate exception —
it is a Django application, not a Eureka client, and the gateway reaches it via
a directly configured URL rather than service discovery.

```
                                   ┌─────────────────────────┐
                                   │   Client apps            │
                                   │  (mobile app, etc.)      │
                                   └────────────┬─────────────┘
                                                │  HTTP
                                                ▼
                                   ┌─────────────────────────┐
                                   │      api-gateway :8866   │
                                   │  Spring Cloud Gateway    │
                                   │  path-based routing      │
                                   └────────────┬─────────────┘
                                                │
                        ┌───────────────────────┼───────────────────────────────┐
                        │ lb://SERVICE-NAME (Eureka-resolved)                    │ hardcoded URL
                        ▼                                                        ▼
        ┌───────────────────────────────────────────────────────┐   ┌───────────────────────────┐
        │                    Eureka service mesh                 │   │   ai_detection_service     │
        │                                                          │   │   (Django + DRF) :8000     │
        │   discovery-server :8761   configuration-server :8888    │   │   NOT a Eureka client —     │
        │   (Netflix Eureka)         (Spring Cloud Config, native) │   │   reached via a fixed        │
        │                                                          │   │   DJANGO_SERVICE_URL          │
        │   ┌─────────────────┐  ┌─────────────────┐               │   │                                │
        │   │ user-management │  │ camera-service   │               │   │  ──▶ Plant.id API (default)   │
        │   │      :8822      │  │      :8877       │──POST /ai/──▶│   │  ──▶ local MobileNetV2 model   │
        │   │  sole identity  │  │  S3 upload,       │  detect/     │   │      (opt-in, USE_LOCAL_MODEL) │
        │   │  authority      │  │  folders          │               │   │  ──▶ own treatment/prevention  │
        │   └────────▲────────┘  └──────────────────┘               │   │      knowledge base            │
        │            │ every other service resolves "who is         │   │  ──▶ Kafka: disease-detected   │
        │            │ calling" via a raw Authorization-header       │   └──────────────┬─────────────────┘
        │            │ forward to GET /api/v1/user/me                                  │
        │            │                                                                 │
        │   ┌────────┴────────┐  ┌──────────────────┐  ┌──────────────────┐            │
        │   │ activities-svc  │  │ market-service    │  │ notification-svc │◀───────────┘
        │   │     :8855       │  │      :8800        │  │      :8833        │  Kafka consumer
        │   │  tasks, fields  │  │  products,         │  │  per-user-scoped   │  (disease-detected,
        │   │  (boundaries)   │  │  requirements      │  │  notifications      │   news, system topics)
        │   └─────────────────┘  └────────▲───────────┘  └────────────────────┘
        │                                 │
        │                    called directly by the mobile app on
        │                    :8800 as well, bypassing the gateway
        └───────────────────────────────────────────────────────────────────────┘

        Infra: PostgreSQL 15 (one instance, one database per service) · Kafka + Zookeeper · Docker Compose
```

Key architectural facts worth internalizing before changing anything:

- **`api-gateway` does no authentication of its own.** It is pure routing +
  CORS. Every downstream service is individually responsible for resolving
  who the caller is (see [Auth Model](#auth-model)).
- **`ai_detection_service` sits outside the Eureka mesh.** The gateway's route
  to it (`/ai/**`, `/admin/**`) is a fixed URL (`DJANGO_SERVICE_URL`), not
  `lb://`. It's the only service in the system reached this way.
- **`market-service` is called two ways.** The gateway can route to it
  (`lb://MARKET-SERVICE`), but the mobile app currently also calls it directly
  on `:8800`, bypassing the gateway — a known inconsistency, not a
  recommended pattern to copy for new integrations.
- **Configuration is centralized.** `configuration-server` serves the
  authoritative YAML for every Spring service from
  `configuration-server/src/main/resources/configurations/`. Each service's
  own `src/main/resources/application.yml` is a local fallback, kept in sync
  by hand — not the source of truth when Config Server is reachable.

## Services

| Service | Port | Stack | Responsibility |
|---|---|---|---|
| `discovery-server` | 8761 | Spring Cloud Eureka | Service registry |
| `configuration-server` | 8888 | Spring Cloud Config (native profile) | Centralized YAML config for every service |
| `api-gateway` | 8866 | Spring Cloud Gateway | Single client entry point, path-based routing, CORS |
| `user-management` | 8822 | Spring Boot + Spring Security | Auth, users, roles, admin — the sole identity authority |
| `camera-service` | 8877 | Spring Boot | Image upload to S3, folder organization, hands off to `ai_detection_service` |
| `activities-service` | 8855 | Spring Boot | Farmer activity/task tracking, field boundary mapping |
| `market-service` | 8800 | Spring Boot | B2B marketplace — products, industry requirements |
| `notification-service` | 8833 | Spring Boot + Kafka consumer | In-app notifications, per-user scoped |
| `ai_detection_service` | 8000 | Django 5.1 + DRF | Disease diagnosis (Plant.id + optional local model), treatment knowledge base |

## Project Structure

```
sarura-backend/
├── discovery-server/            # Eureka registry
│   └── src/main/java/com/sarura/...
├── configuration-server/        # Spring Cloud Config server
│   └── src/main/resources/configurations/   # authoritative per-service YAML
│       ├── api-gateway.yml
│       ├── activities-service.yml
│       ├── camera-service.yml
│       ├── market-service.yml
│       ├── notification-service.yml
│       └── user-management-service.yml
├── api-gateway/                 # Spring Cloud Gateway
│   └── src/main/java/com/sarura/...
├── user-management/             # Identity authority
│   └── src/main/java/com/sarura/user_management/
│       ├── controllers/         # AuthController, UsersController, AdminController
│       ├── security/            # JwtService, JwtAuthFilter, SecurityConfig
│       ├── entities/            # User, Role, Permission
│       ├── services/
│       └── exceptions/handlers/
├── camera-service/               # Image upload + AI hand-off
│   └── src/main/java/com/sarura/camera_service/
│       ├── controller/          # CameraController, FolderController
│       ├── entities/            # Folder
│       ├── services/            # CameraService, FolderService, S3Service
│       └── user/                # UserClient (identity resolution)
├── activities-service/           # Farm activity + field tracking
│   └── src/main/java/com/sarura/activities_service/
│       ├── controller/          # ActivitiesController, FieldController
│       ├── entities/            # Activity, Field
│       ├── utils/               # GeoUtils, GeoPoint (server-side area calc)
│       └── tasks/                # scheduled activity status updates
├── market-service/               # B2B marketplace
│   └── src/main/java/com/sarura/marketservice/
│       └── controllers/         # ProductController, IndustryRequirementController
├── notification-service/         # Kafka-driven notifications
│   └── src/main/java/com/sarura/notifcation_service/
│       └── controller/          # NotificationController
├── ai_detection_service/         # Django AI service
│   ├── ai_detection_service/    # project settings, urls, celery
│   └── detection/
│       ├── views.py             # disease_detect, treatments, detections
│       ├── models.py            # DiseaseDetection, DiseaseTreatment
│       ├── local_model.py       # opt-in local MobileNetV2 inference
│       ├── consumers.py         # legacy/dead Kafka-consumer model path
│       └── ml_models/           # committed .keras model + class index
├── k8s/                          # Kubernetes manifests (alternative to Compose)
├── docker-compose.yml             # builds every service from local source
├── init_db.sql                    # creates one database per service on first boot
├── run.ps1                        # Windows one-command runner
├── Makefile                       # cross-platform one-command runner
└── .env.example                   # placeholder-only config template
```

Each Java service follows the same shape (`controller`/`services`/`entities`/
`repository`/`exceptions`), independently Maven-built (`mvnw`, own `pom.xml`,
own `Dockerfile`) and independently deployable.

## Tech Stack

| Layer | Technology |
|---|---|
| Language / runtime | Java 17, Python 3.11 |
| Service framework | Spring Boot 3.4, Spring Cloud 2024.0.0 (Eureka, Config, Gateway) |
| AI service framework | Django 5.1, Django REST Framework, drf-spectacular |
| Security | Spring Security, JWT (`io.jsonwebtoken` / jjwt), BCrypt |
| Persistence | PostgreSQL 15, Spring Data JPA / Hibernate, Flyway migrations |
| Messaging | Apache Kafka + Zookeeper |
| Object storage | AWS S3 (image uploads) |
| ML (optional path) | TensorFlow / Keras (MobileNetV2, opt-in local inference) |
| Third-party AI | Plant.id API v3 (`health_assessment`) — default diagnosis source |
| API docs | springdoc-openapi (Swagger UI) per Spring service, drf-spectacular for Django |
| Orchestration | Docker Compose (primary), Kubernetes manifests under `k8s/` |

## Key Features

- **Identity & access** — JWT-based auth (HS256, 24h expiry), BCrypt password
  hashing, `FARMER` / `BUYER` / `ADMIN` roles with granular permissions, full
  admin user CRUD, email-verification-gated login, phone-verification
  scaffolding, and a hardened password-reset flow (real expiry, no
  email-enumeration leak).
- **Disease detection** — image upload triggers a hand-off to
  `ai_detection_service`, which calls Plant.id by default; a locally
  fine-tuned MobileNetV2 model is available as a config-gated alternative
  (`USE_LOCAL_MODEL`) for testing, without changing the response shape
  clients receive.
- **Treatment & prevention knowledge base** — a self-hosted, admin-manageable
  set of disease → treatment/prevention records (seeded with diseases
  relevant to Rwanda's major crops — cassava, banana, coffee, beans — plus
  common PlantVillage-taxonomy diseases), independent of Plant.id's own
  data so treatment guidance doesn't depend entirely on a paid third-party
  API.
- **Field systems** — farmers walk a field's GPS boundary in the mobile app;
  the backend computes real hectare area server-side (equirectangular
  projection + shoelace formula — deliberately simple, sized for farm plots
  rather than continent-scale geometry, no PostGIS dependency), and past
  disease detections with GPS coordinates are mapped onto that boundary.
- **Folder organization** — farmers can organize uploaded images into
  folders, backed by real Postgres persistence and S3 key-prefix
  organization (not client-side-only state).
- **Per-user notifications** — Kafka-driven, scoped so a client only ever
  sees broadcast notifications (news/system) plus their own (their own
  disease-detection alerts).
- **B2B marketplace** — product listings and industry buyer requirements as
  first-class, independently queryable resources.

## API Overview

All client traffic is intended to go through `api-gateway` on `:8866`
(`market-service` is the one current exception, called directly by the
mobile client). Route prefixes, as defined in
`configuration-server/src/main/resources/configurations/api-gateway.yml`:

| Path prefix | Routed to | Notes |
|---|---|---|
| `/api/v1/auth/**` | `user-management` | Login, logout, password reset, email/phone verification |
| `/api/v1/user/**` | `user-management` | Profile, self-service, `/api/v1/user/admin/**` for admin CRUD |
| `/api/v1/activities/**` | `activities-service` | Farm activity tracking; `/api/v1/activities/fields` for field boundaries |
| `/api/v1/image/**` | `camera-service` | Image upload/download |
| `/api/v1/folders/**` | `camera-service` | Image folder organization |
| `/api/v1/product/**` | `market-service` | Marketplace product listings |
| `/api/v1/requirements/**` | `market-service` | Industry buyer requirements |
| `/api/v1/notifications/**` | `notification-service` | Per-user notification feed |
| `/ai/**`, `/admin/**` | `ai_detection_service` | Detection, treatments, past detections, Django admin |

Every service with a real domain API exposes Swagger UI once running (see
[Getting Started](#getting-started)) — that's the authoritative, always-current
source for request/response shapes; this table is a map of prefixes, not a
full API reference.

## Auth Model

`user-management` is the **sole identity authority** in the system:

- Issues HS256 JWTs (24h expiry) on login, backed by BCrypt-hashed passwords.
- Owns the `FARMER` / `BUYER` / `ADMIN` role model and permission sets.
- Every other Spring service has no independent authentication filter — each
  resolves "who is calling" by forwarding the caller's raw `Authorization`
  header to `user-management`'s `GET /api/v1/user/me` (a small hand-rolled
  `UserClient`/`RestTemplate` per service).
- `ai_detection_service` (Django) follows the same forward-to-`/me` pattern
  rather than validating the JWT locally.
- `api-gateway` itself does not authenticate requests — auth is entirely a
  downstream-service concern.

## Getting Started

**Prerequisite:** [Docker Desktop](https://www.docker.com/products/docker-desktop/)
installed and running (`docker --version` should work in a terminal).

```bash
git clone <this-repo-url>
cd sarura-backend
```

Then, from the repo root, run the one-command bootstrapper for your platform:

```powershell
# Windows (PowerShell)
.\run.ps1
```

```bash
# Mac / Linux / WSL / Git Bash (or Windows with make installed)
make up
```

On first run, either script copies `.env.example` to `.env` and
auto-generates the two secrets that don't require an external account
(`JWT_SECRET_KEY`, `DJANGO_SECRET_KEY`), then stops and tells you which
remaining values need to be filled in by hand (AWS credentials for S3
uploads, a Plant.id API key). Edit `.env`, then re-run the same command —
it builds every service from local source and provisions one Postgres
database per service on first boot. `.env` is git-ignored; never commit it.
See `.env.example` for the full list of variables and inline notes on where
to obtain each one.

Once everything is up, each Spring service exposes Swagger UI on its own
port (e.g. `http://localhost:8822/swagger-ui.html` for `user-management`),
and `ai_detection_service` exposes one at `http://localhost:8000/swagger-ui/`.
`api-gateway`, `discovery-server`, and `configuration-server` have no
Swagger UI of their own — they carry no domain REST API to document. The
Eureka dashboard is at `http://localhost:8761`.

Additional runner commands (`run.ps1 -Flag` / `make target`): rebuild
(`-Build` / `build`), tail logs (`-Logs` / `logs`), check container status
(`-Status` / `ps`), stop (`-Down` / `down`), stop and wipe the Postgres
volume (`-Clean` / `clean`).

Each Java service can also be run independently outside Docker via
`./mvnw spring-boot:run`, provided `config-server`, `discovery-server`, and
`postgres` are already up and the relevant env vars are exported in your
shell.

## Development Workflow

- **Config changes** go in `configuration-server/src/main/resources/configurations/`
  first — that's what's actually served at runtime. Keep each service's local
  `application.yml` in sync as an offline fallback; don't let them drift.
- **Database schema changes** go through Flyway migrations
  (`src/main/resources/db/migration/V{n}__description.sql`) in the owning
  service. Note that `ddl-auto: update` also runs alongside Flyway in some
  services — be deliberate about which mechanism actually owns a given
  column change.
- **Rebuilding after code changes**: `.\run.ps1 -Build` / `make build`
  rebuilds Docker images from source; `docker-compose up -d --build <service>`
  rebuilds a single service.
- **New capability?** Default to extending an existing service rather than
  standing up a new one, unless it genuinely has a separate data model or
  scaling profile — this codebase has already removed one microservice
  (`news-service`) that existed for a single stateless endpoint nobody
  called.
- **Testing**: automated coverage is currently minimal (each Spring service
  has a scaffold `contextLoads()` test only; the Django service has none) —
  see [Known Limitations](#known-limitations).

## Data & Domain Notes

- **One Postgres instance, one database per service** (`init_db.sql`
  provisions them on first container start) — services do not share tables
  or reach across each other's schemas; all cross-service data access goes
  through HTTP calls or Kafka events, never a shared database connection.
- **Field boundaries are stored as JSON**, not PostGIS geometry — a
  `List<GeoPoint>` serialized into a `TEXT` column. This is a deliberate
  scope decision for farm-plot-sized polygons, not an oversight; area is
  computed server-side with an equirectangular projection + shoelace
  formula rather than a full geospatial engine.
- **Kafka topics**: `disease-detected` (published by `ai_detection_service`
  after a diagnosis, includes the owning farmer's email so
  `notification-service` can scope the resulting alert to the right user),
  plus `news`/`system` topics for broadcast notifications.
- **The local ML model is opt-in, not the default.** `ai_detection_service`
  defaults to calling Plant.id; a fine-tuned MobileNetV2 model can be
  enabled via `USE_LOCAL_MODEL=True` for testing, but its measured accuracy
  on its own class taxonomy is not yet at a bar suitable for a
  farmer-facing default.

## Security Notes

- CORS on `api-gateway` is currently open (`allowedOrigins: "*"`) — treat
  this as a pre-production setting, not a hardened one.
- Auth is enforced per-service via the `Authorization`-header-forward
  pattern described above, not by the gateway — a new service added to this
  system needs to implement that check itself.
- This repository's git history contains earlier commits with now-rotated
  or placeholder credentials that were once hardcoded in source. The
  current codebase reads all secrets from environment variables (see
  `.env.example`), but history should be scrubbed or the repository's
  origin credentials fully rotated before any public release, independent
  of the code-level fix already in place.

## Known Limitations

- No meaningful automated test coverage yet — the single biggest gap in
  this codebase today.
- `ai_detection_service`'s `disease_detect` and `generate_pdf_report`
  endpoints are plain Django views rather than DRF views, so they don't
  appear in the generated OpenAPI schema yet even though Swagger UI itself
  works.
- The camera-service → `ai_detection_service` hand-off is currently
  synchronous inside the upload request; a slow or unavailable Plant.id
  call delays (though does not fail, since the error is caught) the
  upload response.
- `market-service` is reachable through the gateway but is also called
  directly by the mobile client on `:8800` — an inconsistency worth
  resolving client-side, not fixable from this repo alone.
- `detection/consumers.py` contains an older, unrelated local-model
  integration attempt that is dead code (missing model file, TensorFlow
  dependency not active on that path) — distinct from the working, opt-in
  local-model path in `detection/local_model.py`.

## Contributing

This repo doesn't yet have formal contribution guidelines — open an issue
or reach out to a maintainer below before sending a large PR.

### Contributors

- **Elissa DUSABE IRADUKUNDA** — [LinkedIn](https://www.linkedin.com/in/elissa-dusabe-415161256/)
- **Aime Paacifique Abayisenga**

## License

No license file is currently included in this repository. All rights are
reserved by default until a license is added — contact the maintainers
before reusing or redistributing any part of this codebase.
