# Home Repair Service Hub: Spring Boot Lab 02

[![CI](https://github.com/Fushiguro6286/home-repair-service-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/Fushiguro6286/home-repair-service-hub/actions/workflows/ci.yml)

A REST API for **customer profiles** and the **repair requests** they raise. Every repair request belongs to the customer who requested it.

- **Modules:** `CustomerProfile` (the profile) and `RepairRequest` (the listing). Each module has a REST controller, a service and a JPA repository.
- **Base package:** `edu.sst.homerepairservicehub`. The entry point is `HomeRepairServiceHubApplication`.
- **Stack:** Spring Boot 4.1.2, Spring Data JPA (Hibernate 7), PostgreSQL, Bean Validation, Java 17+.
- **Out of scope for Lab 02:** authentication, pagination and a global error handler (as the lab sheet states). Provider accounts, quotes, booking, private addresses and job tracking belong to later labs.

All profiles and descriptions used here are fictional demo data.

## Contents

1. [Setup](#1-setup)
2. [Project structure](#2-project-structure)
3. [Endpoints](#3-endpoints)
4. [Example requests](#4-example-requests)
5. [DTO decisions](#5-dto-decisions)
6. [Repository queries](#6-repository-queries)
7. [Verification results](#7-verification-results)
8. [Postman collection and request checklist](#8-postman-collection-and-request-checklist)
9. [Troubleshooting](#9-troubleshooting)

---

## 1. Setup

### Database (PostgreSQL)

1. Create the role and database once, as a PostgreSQL superuser. Edit the password in the file first.
   ```bash
   psql -U postgres -f db/setup.sql
   ```
   This creates the role `home_repair` and the database `home_repair_service_hub`.
2. Give the app your credentials. **No password is committed.** Choose one of these:
   - copy `local.properties.example` to `local.properties` (git-ignored) and fill it in, or
   - set the environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

   Defaults: `DB_URL=jdbc:postgresql://localhost:5432/home_repair_service_hub`, `DB_USERNAME=home_repair`.

   To use a schema inside an existing database instead, add `?currentSchema=<schema>` to the URL and set `spring.jpa.properties.hibernate.default_schema=<schema>`.

Hibernate creates the tables on first start (`ddl-auto=update`) and keeps the data across restarts:

| Table | Holds |
|---|---|
| `customer_profiles` | `id` (identity), `name`, `email` (unique constraint `uk_customer_profiles_email`), `description` |
| `customer_profile_tags` | `customer_profile_id` → `customer_profiles.id`, `tag` |
| `repair_requests` | `id` (identity), `title`, `description`, `customer_id` NOT NULL → `customer_profiles.id` (FK `fk_repair_requests_customer`) |
| `repair_request_tags` | `repair_request_id` → `repair_requests.id`, `tag` |

### Run

```bash
./mvnw spring-boot:run                 # Windows: mvnw.cmd spring-boot:run
# or
./mvnw package && java -jar target/home-repair-service-hub-0.0.1-SNAPSHOT.jar
```

The API listens on `http://localhost:8080`.

### Tests

```bash
./mvnw test
```

The tests use an **in-memory H2 database** (`src/test/resources/application.properties`), so they need no PostgreSQL. `HomeRepairServiceHubApplicationTests` starts the full application and calls the endpoints through MockMvc. `TagsTest` unit-tests the tag rules. GitHub Actions (`.github/workflows/ci.yml`) runs `./mvnw verify` on every push to `main` and on every pull request.

---

## 2. Project structure

```
src/main/java/edu/sst/homerepairservicehub
├── HomeRepairServiceHubApplication.java   Spring Boot entry point
├── controller/   CustomerProfileController (/api/profiles), RepairRequestController (/api/listings): HTTP only
├── service/      CustomerProfileService, RepairRequestService: rules, owner checks, DTO mapping; Tags (shared tag rules)
├── repository/   CustomerProfileRepository, RepairRequestRepository (JpaRepository + named queries)
├── entity/       CustomerProfile, RepairRequest (JPA entities, @ManyToOne owner relationship)
├── dto/          <Entity>CreateRequest / ReplaceRequest / PatchRequest / Response for both entities
└── exception/    ResourceNotFoundException (404), DuplicateEmailException (409)
```

Entities never leave the service layer. Controllers accept request DTOs and return response DTOs.

---

## 3. Endpoints

### `CustomerProfileController`: `/api/profiles`

| HTTP | Path | Java method | Body | Success | Errors |
|---|---|---|---|---|---|
| POST | `/api/profiles` | `create` | `CustomerProfileCreateRequest` | 201 + `Location` | 400, 409 |
| GET | `/api/profiles` | `findAll` | none | 200 `[CustomerProfileResponse]` | none |
| GET | `/api/profiles/{id}` | `findById` | none | 200 | 400 (non-numeric id), 404 |
| PUT | `/api/profiles/{id}` | `replace` | `CustomerProfileReplaceRequest` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | `patch` | `CustomerProfilePatchRequest` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=…` | `searchByTag` | none | 200 (`[]` if no match) | 400 (missing or blank `tag`) |

### `RepairRequestController`: `/api/listings`

| HTTP | Path | Java method | Body | Success | Errors |
|---|---|---|---|---|---|
| POST | `/api/listings` | `create` | `RepairRequestCreateRequest` | 201 + `Location` | 400, 404 (unknown owner) |
| GET | `/api/listings` | `findAll` | none | 200 `[RepairRequestResponse]` | none |
| GET | `/api/listings/{id}` | `findById` | none | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | `replace` | `RepairRequestReplaceRequest` | 200 | 400, 404 |
| PATCH | `/api/listings/{id}` | `patch` | `RepairRequestPatchRequest` | 200 | 400, 404 |
| GET | `/api/listings/search?tag=…` | `searchByTag` | none | 200 (`[]` if no match) | 400 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | none | 200 (`[]` if the owner has none) | 404 (unknown owner) |

Each controller method delegates to the service method of the same name. The services' return types are those required by the lab sheet: `CustomerProfileResponse`, `List<CustomerProfileResponse>`, `RepairRequestResponse` and `List<RepairRequestResponse>`.

**Status rules**
- **201** for create (with a `Location` header) and **200** for reads and updates.
- A search or list with no matches returns **200 `[]`**, never 404.
- **400**: failed validation, malformed JSON, a non-numeric id, or a missing or blank `tag`.
- **404**: unknown record id, an unknown `ownerId` on create, or an unknown owner in `/by-owner/{ownerId}`.
- **409**: the contact email is already used by another profile. The comparison ignores case.
- Errors use Spring Boot's default error JSON with a readable `message`, as no global handler is used (out of scope). Validation errors also list the failing fields in `errors`.

---

## 4. Example requests

The walkthrough from the lab sheet:

```bash
# 1. Create the customer
curl -i -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
```
```http
HTTP/1.1 201
Location: http://localhost:8080/api/profiles/1

{"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}
```

```bash
# 2. Create the repair request under that profile
curl -i -X POST http://localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}'
```
```json
{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1,"ownerName":"Sam Patel"}
```

```bash
# 3. Find each record by tag (any case), then retrieve the listing through its owner
curl "http://localhost:8080/api/profiles/search?tag=North-DISTRICT"   # -> [Sam Patel]
curl "http://localhost:8080/api/listings/search?tag=PLUMBING"         # -> [Leaking kitchen tap]
curl  http://localhost:8080/api/listings/by-owner/1                   # -> [Leaking kitchen tap]
```

Partial update. Only `title` changes; `description`, `tags` and the owner stay as they were:

```bash
curl -X PATCH http://localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"title":"Leaking kitchen mixer tap"}'
```
```json
{"id":1,"title":"Leaking kitchen mixer tap","description":"Kitchen tap leaks at the base when turned on","tags":["plumbing","kitchen"],"ownerId":1,"ownerName":"Sam Patel"}
```

Full replacement (PUT must carry every editable field):

```bash
curl -X PUT http://localhost:8080/api/profiles/2 -H "Content-Type: application/json" \
  -d '{"name":"Lena Ortiz-Park","email":"lena.park@example.test","description":"Customer in Harbour District","tags":["harbour-district"]}'
```

Error examples:

```json
// GET /api/listings/by-owner/999999  -> 404
{"timestamp":"…","status":404,"error":"Not Found","message":"Customer profile not found with id 999999","path":"/api/listings/by-owner/999999"}

// POST /api/profiles with an email already used (SAM@Example.TEST)  -> 409
{"status":409,"error":"Conflict","message":"A customer profile with email sam@example.test already exists", …}
```

---

## 5. DTO decisions

The DTOs are Java records in `edu.sst.homerepairservicehub.dto`, named `<Entity>CreateRequest`, `<Entity>ReplaceRequest`, `<Entity>PatchRequest` and `<Entity>Response`. The server never accepts a client-supplied `id`.

### CustomerProfile

| DTO | Fields | Rules |
|---|---|---|
| `CustomerProfileCreateRequest` | `name`, `email`, `description`, `tags` | `name` required, ≤ 100 chars; `email` required, valid, ≤ 254, unique; `description` required, ≤ 500 (a general service area, never a private address); `tags` optional (null → none), ≤ 20 tags, each non-blank, ≤ 50 chars |
| `CustomerProfileReplaceRequest` | same | **every field required, including `tags`** (send `[]` for no tags), because PUT is the full editable state |
| `CustomerProfilePatchRequest` | same, all optional | see the null rules below |
| `CustomerProfileResponse` | `id`, `name`, `email`, `description`, `tags` | no repair requests nested; use `/api/listings/by-owner/{id}` |

### RepairRequest

| DTO | Fields | Rules |
|---|---|---|
| `RepairRequestCreateRequest` | `title`, `description`, `tags`, `ownerId` | `title` required, ≤ 150; `description` required, ≤ 1000; `tags` as above; `ownerId` required, must be an existing profile (404 otherwise) |
| `RepairRequestReplaceRequest` | `title`, `description`, `tags` | all required. **No `ownerId`**: a request always stays with the customer who raised it. This is the main reason the replace DTO differs from the create DTO. |
| `RepairRequestPatchRequest` | `title`, `description`, `tags`, all optional | see the null rules below; the owner cannot change |
| `RepairRequestResponse` | `id`, `title`, `description`, `tags`, `ownerId`, `ownerName` | the owner appears as an id and name summary, not a nested entity (no recursion) |

### PUT vs PATCH and explicit `null`

- **PUT** overwrites every editable field. A missing or null required field returns **400**, so a partial body can never silently wipe data. The `id` (and for repair requests the owner) is kept.
- **PATCH** changes only supplied fields.
  - **An omitted field and an explicit `null` both mean "leave unchanged".** All text fields are required on the entity, so `null` can never clear them. Records cannot tell "absent" from `null`, and treating both the same is the safe choice.
  - A supplied text field must not be blank. `{"name": "   "}` returns 400.
  - `tags` replaces the whole list when supplied. `"tags": []` removes all tags.
  - Changing `email` through PATCH or PUT is checked for conflicts against **other** profiles. Keeping your own email is fine.
- Verified: `PATCH {"description": "…", "name": null}` changed only the description; name and tags were kept.

### Normalisation

- **Email** is trimmed and stored in lower case. The database's unique constraint is therefore effectively case-insensitive, and the service checks `findByEmailIgnoreCase` first to return a clean 409. If two requests race, the constraint violation is also translated to 409.
- **Tags** are trimmed, and repeats that differ only in case are dropped (the first spelling is kept). For example, `["tiling","Plumbing","plumbing"]` is stored as `["tiling","Plumbing"]`.
- Text fields are trimmed.

---

## 6. Repository queries

Both repositories extend `JpaRepository<Entity, Long>` and reuse the inherited `save`, `findById`, `findAll` (sorted by id) and `existsById`.

| Repository | Method | Implementation |
|---|---|---|
| `CustomerProfileRepository` | `findByEmailIgnoreCase(String email)` | derived query; contact-email check |
| `CustomerProfileRepository` | `findDistinctByTag(String tag)` | `SELECT DISTINCT c FROM CustomerProfile c JOIN c.tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY c.id` |
| `RepairRequestRepository` | `findDistinctByTag(String tag)` | `SELECT DISTINCT r FROM RepairRequest r JOIN r.tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY r.id` |
| `RepairRequestRepository` | `findByOwner_Id(Long ownerId)` | derived from the `owner` relationship field (`RepairRequest.owner` → `CustomerProfile.id`) |

- Custom JPQL uses **bound parameters** (`:tag`). Nothing is concatenated into a query.
- A tag must match **completely**, ignoring case. `north` does not match `north-district`.
- `DISTINCT` makes sure a record carrying the same tag twice is returned once.
- `RepairRequestService.findByOwnerId` calls `existsById` on the profile first, so an unknown owner gives **404** while a known owner with no requests gives **`[]`**.

---

## 7. Verification results

All checks pass on 2026-12-16.

### Automated tests (`./mvnw test`, H2)

**11 tests, 0 failures.**

- `HomeRepairServiceHubApplicationTests` (5 integration tests): the lab walkthrough, whole-tag and case-insensitive search with no duplicates, PUT vs PATCH with explicit null, owner and field preservation on PATCH, and the 400, 404 and 409 cases.
- `TagsTest` (6 unit tests): trimming, case-insensitive de-duplication that keeps the first spelling and order, null handling, and the 400 for a blank search tag.

### Query count

Tag collections and owners are batch-loaded (`@BatchSize`), so the list endpoints run a fixed number of queries however many rows there are. This was measured with SQL logging against PostgreSQL, with 3 profiles and 2 requests:

| Endpoint | Before | After |
|---|---|---|
| `GET /api/profiles` | 4 SELECTs (1 + one per profile) | 2 |
| `GET /api/listings` | 5 SELECTs (1 + tags and owner per request) | 3 |

### Against PostgreSQL 19 (packaged jar, `scripts/verify.sh`)

**Phase 1: 38/38 passed.**

| # | Check | Expected | Result |
|---|---|---|---|
| P1, L1 | Create Sam Patel, then "Leaking kitchen tap" under him (walkthrough) | 201 + generated id | ✅ id 1 / id 1, `ownerId: 1` |
| P2, L2, L3 | Search `North-DISTRICT`, `PLUMBING`; listings by owner 1 | 200, one match each | ✅ |
| P4–L6 | List and retrieve both modules | 200, DTO fields only | ✅ responses contain only the DTO fields |
| P6 | Two profiles tagged `north-district` / `North-District`, searched as `NORTH-district` | both, once each | ✅ 2 results |
| L7 | Listing tagged `["tiling","Plumbing","plumbing"]` | stored once, found once | ✅ tags `["tiling","Plumbing"]` |
| P7, P8 | No match / partial tag `north` | `[]` | ✅ |
| P9, P10 | Blank / missing `tag` | 400 | ✅ |
| P11, L8 | PUT full state | 200, id kept | ✅ |
| P12 | PUT with only `name` | 400 | ✅ |
| P13 | PATCH `{"description": …, "name": null}` | only description changes | ✅ name and tags kept |
| P14 | PATCH blank name | 400 | ✅ |
| L9 | PATCH listing title only | other fields and owner kept | ✅ |
| E1–E3 | Duplicate email in another case (POST, PATCH, PUT) | 409 | ✅ |
| E4–E7 | Invalid body, missing `ownerId`, malformed JSON, non-numeric id | 400 | ✅ |
| E8–E12 | Missing profile/listing (GET, PUT, PATCH); listing for unknown owner | 404 | ✅ |
| E13 | `/by-owner/999999` (unknown owner) | 404 | ✅ |
| E14 | `/by-owner/{id}` for an existing owner with no requests | 200 `[]` | ✅ |

**Phase 2, after stopping and restarting the application: 4/4 passed.** All three profiles and both repair requests were returned with their updated values (for example, the patched title "Leaking kitchen mixer tap"). The rows were also checked directly in `psql`: `customer_profiles`, `customer_profile_tags`, `repair_requests` (with the FK `customer_id`) and `repair_request_tags`.

---

## 8. Postman collection and request checklist

- **Postman:** import `postman/HomeRepairServiceHub-Lab02.postman_collection.json` (32 requests, each with tests) and set `baseUrl` if it is not `http://localhost:8080`.
  1. Run folders **1 Customer profiles**, **2 Repair requests (listings)** and **3 Lookups and errors** in order.
  2. Restart the application.
  3. Run folder **4 After restart (persistence)**.

  Each run generates a new `run` id that is added to emails and tags, so the collection can be re-run against the same database.
- **Command line:** `scripts/verify.sh phase1`, then restart the app and run `SAM=<id> TAP=<id> scripts/verify.sh phase2` (the ids are printed at the end of phase 1). This needs `bash` and `curl`. Run phase 1 against an empty database, because it uses the fixed walkthrough emails.

---

## 9. Troubleshooting

| Problem | Fix |
|---|---|
| `password authentication failed for user "home_repair"` | The password in `local.properties` (or `DB_PASSWORD`) does not match the one in `db/setup.sql`. |
| `database "home_repair_service_hub" does not exist` | Run `db/setup.sql` first. |
| App does not pick up `local.properties` | Start it from the project root. In IntelliJ, set the run configuration's working directory to this folder. |
| `Port 8080 was already in use` | Stop the other process, or start with `--server.port=8081` and change `baseUrl`. |
| 400 with no obvious reason | Read the `errors` array in the response: it lists every field that failed validation. |
