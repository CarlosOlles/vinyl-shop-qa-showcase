# app: the Spring Boot service

REST API, OpenAPI docs and health check for the vinyl shop. From Task 07 it also serves the built frontend (one deployable, [ADR 0003](../docs/adr/0003-single-deployable.md)).

## Layout

Base package `io.github.carlosolles.vinylshop`, layered `controller → service → repository`, with `domain` for the model. Each package's `package-info.java` states what belongs there and what it may depend on.

## Configuration

Everything is in [`src/main/resources/application.yml`](src/main/resources/application.yml).

| Profile | Used for | Differences from the defaults |
| --- | --- | --- |
| none (defaults) | the container image, in Compose and CI | `DB_URL` required; health shows only `UP`/`DOWN` |
| `local` | a developer machine with the Compose database (Task 04) | `DB_URL` defaults to `jdbc:postgresql://localhost:5432/vinyl_shop`; health shows component details |
| `test` | automated tests | no banner; health shows component details |

Environment variables (never committed: a git-ignored `.env` locally, created from `.env.example` in CI):

| Variable | Required | Meaning |
| --- | --- | --- |
| `DB_URL` | yes (except with `local`) | JDBC URL, e.g. `jdbc:postgresql://host:5432/vinyl_shop?sslmode=require` |
| `DB_USERNAME` | yes | database user |
| `DB_PASSWORD` | yes | database password |
| `DB_NAME`, `DB_PORT` | no | Compose only: database name (default `vinyl_shop`) and host port (default `5432`) |
| `APP_PORT` | no | Compose only: host port of the app container (default `8080`) |
| `JAR_SOURCE` | no | Compose only: `source` (default) builds the jar inside the image build, `prebuilt` packages `app/build/libs/*.jar` (see [Container image](#container-image)) |
| `JAVA_TOOL_OPTIONS` | no | set by the image to the JVM flags below; overriding it replaces all of them |

Locally all of them come from the root `.env` (template: [`.env.example`](../.env.example)), read by both Compose and `bootRun` ([ADR 0007](../docs/adr/0007-database-settings-from-db-env-vars.md)).

`ApplicationConfigTest` fails the build if a username or password in `application.yml` gets a literal value or a `${VAR:default}` fallback.

## Endpoints

| Path | What |
| --- | --- |
| `/` | catalogue page (`index.html` from the built frontend, Spring Boot's welcome page) |
| `/record.html` | record detail page |
| `/cart.html` | cart page |
| `GET /api/records?page=0&size=20` | the catalogue, one page at a time (Task 17): zero-based `page` (default 0), `size` default 20 and capped at 100, ordered by id unless `sort` says otherwise; a page past the last one is an empty 200 with the totals; invalid values are 400 Problem Details naming the parameter. Optional filters (Task 19), combined with AND and with pagination: `yearFrom` and `yearTo` (inclusive, either alone), `label` and `style` (exact, case-sensitive match with a value from the facets), `format` (`LP`, `EP` or `SINGLE`); an empty value means no filter, an unknown format, a non-integer year or `yearFrom > yearTo` is a 400. Optional search `q` (Task 20), combined with the filters and pagination: artist or title contains the term, ignoring case and accents (`camaron` finds `Camarón`, through PostgreSQL `unaccent`), surrounding and repeated spaces ignored, `%` and `_` matched literally; an empty or blank `q` means no search (D9). Optional order `sort` (Task 81), combined with all of them: `PRICE_ASC`, `PRICE_DESC`, `YEAR_ASC`, `YEAR_DESC` or `NEWEST` (the last one added first); records with the same price or year go by id, an empty value means the default order and an unknown one is a 400. Rules: [API conventions](../docs/api-conventions.md), sections 5, 6 and 10 |
| `GET /api/records/facets` | the filter values that exist (Task 19): distinct `labels` and `styles` (alphabetical), `formats` present (by name), and `minYear` / `maxYear` of the catalogue (`null` only when it is empty). Always the whole catalogue, never narrowed by a filter |
| `GET /api/records/{id}` | one record with every field (Task 18): artist, title, year, label, style, format, price (two-decimal string) and stock. An id that is not a 64-bit integer (`abc`, `1.5`) is a 400; an id no record has (0 and negative ids included) is a 404, both Problem Details. Rules: [API conventions](../docs/api-conventions.md), sections 3 and 7 |
| `POST /api/carts` | creates an empty anonymous cart (Task 22): 201 with its `Location` and the cart. Its random UUID is the only key to it |
| `GET /api/carts/{id}` | the cart: `items` (record id, artist, title, price, quantity, line total) and `total`, amounts as two-decimal strings. Every cart endpoint answers with this same object |
| `POST /api/carts/{id}/items` | body `{"recordId": 42, "quantity": 1}`: adds the record, or raises its quantity if it is already in the cart. More copies than the stock, counting the ones already in the cart, are a 409 and change nothing (Task 83) |
| `PUT /api/carts/{id}/items/{recordId}` | body `{"quantity": 4}`: sets the quantity. Raising it above the stock is a 409; a cart that already holds more can be lowered |
| `DELETE /api/carts/{id}/items/{recordId}` | removes the record from the cart. For all cart endpoints, an unknown cart or record, or a record that is not in the cart, is a 404; a cart id that is not a UUID or a quantity that is not an integer of at least 1 is a 400. Every answer under `/api/carts`, errors included, carries `Cache-Control: no-store`, so the browser never shows an old cart (Task 45). Rules: [API conventions](../docs/api-conventions.md), sections 8 to 10 |
| `/actuator/health` | liveness check for Compose and CI; the only Actuator endpoint exposed over HTTP |
| `/v3/api-docs`, `/v3/api-docs.yaml` | OpenAPI 3.0 spec generated by springdoc. The build fails if it differs from the committed [`docs/openapi.yaml`](../docs/openapi.yaml) (Task 23); after an intended API change run `./gradlew updateOpenApiBaseline` and commit the result ([test strategy](../docs/test-strategy.md#openapi-baseline)) |
| `/swagger-ui.html` | Swagger UI (redirects to `/swagger-ui/index.html`) |

## Running it

The app needs PostgreSQL to start. Locally that is the Compose database (needs a running Docker engine):

```sh
cp .env.example .env                 # once; throwaway local credentials
docker compose up -d --wait postgres # PostgreSQL 18, healthy when it accepts connections
./gradlew :app:bootRun               # local profile, credentials from .env
curl localhost:8080/actuator/health  # {"status":"UP",...}
curl "localhost:8080/api/records?page=0&size=5"  # first 5 records of the catalogue
curl "localhost:8080/api/records?style=Jazz&yearFrom=1970&yearTo=1980"  # filtered, both years inclusive
curl "localhost:8080/api/records?q=camaron"  # search: artist or title, case and accents ignored
curl localhost:8080/api/records/facets  # labels, styles, formats and year span for the filters
curl localhost:8080/api/records/1    # one record; an unknown id answers 404 Problem Details
curl -X POST localhost:8080/api/carts  # a new cart; use its id below
curl -X POST localhost:8080/api/carts/<id>/items -H 'Content-Type: application/json' -d '{"recordId": 1, "quantity": 2}'
```

`bootRun` reads the root `.env` and activates the `local` profile unless `SPRING_PROFILES_ACTIVE` is already set; variables set in the shell win over `.env` ([ADR 0007](../docs/adr/0007-database-settings-from-db-env-vars.md)). `docker compose down` stops the database and keeps the data; `docker compose down -v` also deletes the volume, which is needed after changing the credentials in `.env`.

## Container image

The root [`Dockerfile`](../Dockerfile) builds the image that Compose and the CI end-to-end jobs run. It is multi-stage: Gradle builds the jar (with the frontend inside) on a Temurin 25 JDK, Spring Boot's layered extraction splits it so a code change only replaces the last small layer, and the runtime stage is a Temurin 25 JRE on Alpine running as the non-root user `app`. No Spring profile is active in the container, so it runs with the production defaults and the `DB_*` variables from its environment.

The whole stack, from a fresh clone (needs a running Docker engine only):

```sh
cp .env.example .env                  # once
docker compose up --build -d --wait   # postgres healthy, then the app; returns when both are healthy
curl localhost:8080/actuator/health   # {"groups":["liveness","readiness"],"status":"UP"}
curl localhost:8080/                  # the catalogue page HTML
docker compose down                   # add -v to also delete the database volume
```

Compose starts the app only once PostgreSQL is healthy, points it at `jdbc:postgresql://postgres:5432/${DB_NAME}` on the Compose network (the `DB_URL` in `.env` is for `bootRun` and is not used), checks `/actuator/health` every 5 seconds with a 60-second start grace period, and limits the container to 512 MB.

To package a jar Gradle already built and tested instead of compiling again (what CI does), pass `JAR_SOURCE=prebuilt`; the Gradle stage is then skipped:

```sh
./gradlew :app:bootJar
docker build --build-arg JAR_SOURCE=prebuilt -t vinyl-shop-app .
# or, with Compose: JAR_SOURCE=prebuilt docker compose up --build -d --wait
```

The image build runs only `:app:bootJar`, not the tests: those run in Gradle and CI. [`.dockerignore`](../.dockerignore) keeps `.env`, `.git`, `node_modules` and build output (except `app/build/libs/`) out of the build context.

## Schema migrations

Flyway owns the schema: on startup it applies the scripts in [`src/main/resources/db/migration`](src/main/resources/db/migration), and Hibernate only validates the entities against the result (`ddl-auto: validate`). Files must be named `V<n>__<description>.sql`; a misnamed file fails startup (`validate-migration-naming`) instead of being skipped silently. An applied migration is never edited: a change is a new version.

| Version | Content | Task |
| --- | --- | --- |
| V1 | `unaccent` extension (accent-insensitive search) | 04 |
| V2–V3 | catalogue schema and seed data | 16 |
| V4 | cart | 21 |
| V5 | discount codes, their seed data and the code of a cart | 85 |

## JVM memory

The image was sized for a small free server. The shop is not deployed (plan, D12), but the limit stays: Compose and CI run it with the same 512 MB, so a change that needs much more memory is noticed.

Render's free web service gives the container **512 MB of RAM and less than one CPU** ([render.com/pricing](https://render.com/pricing), checked 2026-12-15). The JVM's defaults are sized for a bigger machine: it takes a quarter of the RAM as maximum heap and picks its garbage collector from the CPU count. The container image sets the four flags below through `JAVA_TOOL_OPTIONS` (Task 08). Under the Compose 512 MB limit the JVM picks a 384 MB maximum heap, and the idle app used about 215 MB (measured 2026-12-15, Task 08):

| Setting | Why |
| --- | --- |
| `-XX:MaxRAMPercentage=75` | heap up to about 384 MB, sized from the container limit, not the host's RAM; the rest is left for metaspace, thread stacks and native memory |
| `-XX:+UseSerialGC` | the cheapest collector in memory and threads; with a fraction of a CPU a parallel or concurrent collector only adds overhead |
| `-XX:MaxMetaspaceSize=128m` | turns a class-loading leak into a clear `OutOfMemoryError: Metaspace` instead of the container being killed by the platform |
| `-Xss512k` | halves the default 1 MB per-thread stack; Tomcat's thread pool is the main consumer |

If memory is still short, `spring.main.lazy-initialization=true` and a smaller Tomcat thread pool (`server.tomcat.threads.max`) are the next steps (plan section 1).
