# Independent Makers Marketplace — Lab 02

A Spring Boot REST API with two persisted modules:

- **SellerProfile**: a directory of sellers.
- **Product**: a catalog of listings. Each listing belongs to one seller profile.

Base package: `edu.sst.independentmakersmarketplace`. Entry point: `IndependentMakersMarketplaceApplication`.

## Project layout

```
src/main/java/edu/sst/independentmakersmarketplace/
├── IndependentMakersMarketplaceApplication.java
├── controller/   SellerProfileController, ProductController
├── service/      SellerProfileService, ProductService
├── repository/   SellerProfileRepository, ProductRepository
├── entity/       SellerProfile, Product
└── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response
```

## Setup and database

Requirements: JDK 21. The Maven wrapper is included, so you don't need to install Maven.

```bash
./mvnw spring-boot:run          # start on http://localhost:8080
./mvnw test                     # run the context-load test
```

The app uses an **H2 file database** (a relational database), configured in `src/main/resources/application.properties`:

| Property | Value |
|---|---|
| `spring.datasource.url` | `jdbc:h2:file:./data/marketplace` |
| `spring.datasource.username` | `sa` (empty password) |
| `spring.jpa.hibernate.ddl-auto` | `update`: tables are created on first start and kept afterwards |

The data is stored in `./data/marketplace.mv.db`, so records survive a restart. To start with an empty database, stop the app and delete the `data/` folder. The folder is git-ignored.

Tables that Hibernate creates:

- `seller_profile` (id, shop_name, email **unique**, description) and `seller_profile_categories`
- `product` (id, name, description, `seller_id` **FK → seller_profile.id, not null**) and `product_tags`

## Data model

| Entity | Fields |
|---|---|
| `SellerProfile` | `Long id` (generated), `String shopName`, `String email` (unique), `String description`, `Set<String> categories` |
| `Product` | `Long id` (generated), `String name`, `String description`, `Set<String> tags`, `SellerProfile owner` (`@ManyToOne`, column `seller_id`) |

The relationship is persisted through JPA as `@ManyToOne` from `Product.owner` to `SellerProfile`. One profile can own many listings. A listing can't exist without an existing profile: the column is not null, and the service checks that the owner exists.

### Repository methods

| Repository | Method | Implementation |
|---|---|---|
| `SellerProfileRepository` | `findByEmailIgnoreCase` | Derived query |
| `SellerProfileRepository` | `findDistinctByTag` | `select distinct s from SellerProfile s join s.categories c where lower(c) = lower(:tag)` |
| `ProductRepository` | `findDistinctByTag` | `select distinct p from Product p join p.tags t where lower(t) = lower(:tag)` |
| `ProductRepository` | `findByOwner_Id` | Derived query on `owner.id` |

The tag queries use a bound parameter (`:tag`). They match a complete tag regardless of case, and `distinct` returns each record once.

## DTO decisions

All DTOs are Java `record`s in `edu.sst.independentmakersmarketplace.dto`. Controllers accept and return DTOs only. Entities never leave the service layer.

| DTO | Fields | Rules |
|---|---|---|
| `SellerProfileCreateRequest` | shopName, email, description, categories | All required. Email must be valid. At least one category. |
| `SellerProfileReplaceRequest` | shopName, email, description, categories | Same as create: PUT sends the full editable state. |
| `SellerProfilePatchRequest` | shopName?, email?, description?, categories? | Every field is optional. A supplied value must be valid. |
| `SellerProfileResponse` | id, shopName, email, description, categories | |
| `ProductCreateRequest` | name, description, tags, sellerId | All required. sellerId must refer to an existing profile. |
| `ProductReplaceRequest` | name, description, tags, sellerId | Same as create. PUT can move a listing to another owner. |
| `ProductPatchRequest` | name?, description?, tags?, sellerId? | Every field is optional. |
| `ProductResponse` | id, name, description, tags, sellerId | The owner is returned as `sellerId`, not as a nested entity. |

Other decisions:

- **IDs come from the server.** No request DTO has an `id` field. The path `{id}` selects the record, and the generated ID never changes on PUT or PATCH.
- **Tags and categories are normalized.** Values are trimmed and lower-cased before they are saved, and duplicates are dropped (they are stored as a `Set`). For example, `["Pottery","pottery"]` is stored as `["pottery"]`.
- **Emails are unique regardless of case.** The service uses `findByEmailIgnoreCase` and returns `409` if another profile already uses the address. `CLAY@example.test` conflicts with `clay@example.test`. Keeping your own email on PUT or PATCH is not a conflict. The database unique constraint backs this up, and any violation it catches is also returned as `409`.

### PUT and PATCH rules, and explicit `null`

- **PUT** replaces the full editable state. A missing or `null` field returns `400`.
- **PATCH** changes only the fields you send. A field that is **omitted or sent as explicit `null` is left unchanged**. PATCH therefore can't clear a field, which is intended: every field is required on the entity. A value you do supply must be valid. A blank string, an empty tag or category list, or an invalid email returns `400`. An unknown `sellerId` returns `404`. A duplicate email returns `409`.

## Status codes

| Situation | Status |
|---|---|
| Create | `201 Created` |
| Read, list, search, PUT, PATCH | `200 OK` |
| A search or list with no matches | `200` with `[]` |
| Validation failure, malformed JSON, missing or blank `tag`, non-numeric id | `400 Bad Request` |
| Unknown profile or listing id, or an unknown owner (`sellerId`, `/by-owner/{ownerId}`) | `404 Not Found` |
| Duplicate contact email | `409 Conflict` |

The lab rules out a global error handler. Instead, services throw `ResponseStatusException`, and bean validation (`@Valid`) failures go through Spring's default handling, which returns `400`.

## Endpoints

### Seller profiles: `/api/profiles`

| HTTP | Path | Method |
|---|---|---|
| POST | `/api/profiles` | `create` |
| GET | `/api/profiles` | `findAll` |
| GET | `/api/profiles/{id}` | `findById` |
| PUT | `/api/profiles/{id}` | `replace` |
| PATCH | `/api/profiles/{id}` | `patch` |
| GET | `/api/profiles/search?tag=…` | `searchByTag` |

### Listings: `/api/listings`

| HTTP | Path | Method |
|---|---|---|
| POST | `/api/listings` | `create` |
| GET | `/api/listings` | `findAll` |
| GET | `/api/listings/{id}` | `findById` |
| PUT | `/api/listings/{id}` | `replace` |
| PATCH | `/api/listings/{id}` | `patch` |
| GET | `/api/listings/search?tag=…` | `searchByTag` |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` |

### Sample walkthrough (from the lab sheet)

```bash
# 1. Create the seller profile -> 201
curl -i -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "description": "Makes ceramic kitchenware",
  "categories": ["ceramics"]
}'
# {"id":1,"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","categories":["ceramics"]}

# 2. Create a listing under that profile -> 201
curl -i -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "name": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "tags": ["drinkware"],
  "sellerId": 1
}'
# {"id":1,"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"sellerId":1}

# 3. Find each record by tag (case does not matter)
curl 'localhost:8080/api/profiles/search?tag=CeRaMiCs'
curl 'localhost:8080/api/listings/search?tag=DRINKWARE'

# 4. Retrieve the listing through its owner
curl localhost:8080/api/listings/by-owner/1
```

### Update examples

```bash
# PATCH one field: the other fields are kept
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' \
  -d '{"description":"Makes ceramic kitchenware and planters"}'

# PATCH with explicit null: no change
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"shopName":null}'

# PUT the full state
curl -X PUT localhost:8080/api/listings/1 -H 'Content-Type: application/json' -d '{
  "name":"Glazed tea mug","description":"Handmade blue stoneware mug, 350ml","tags":["drinkware"],"sellerId":1}'
```

## Request checklist / Postman

Import [`postman/IndependentMakersMarketplace.postman_collection.json`](postman/IndependentMakersMarketplace.postman_collection.json) into Postman. Its `baseUrl` variable defaults to `http://localhost:8080`. Run the requests in order against an empty database, because the collection assumes the profile is created as id 1. Each request has a test that checks the expected status code, so you can run the whole folder with the Collection Runner.

## Verification results

These were run against a fresh H2 file database with the packaged jar (`java -jar target/*.jar`). Every result matched what was expected.

| # | Request | Expected | Actual |
|---|---|---|---|
| 1 | POST `/api/profiles` Clay Studio | 201, id 1 | ✅ 201 `{"id":1,"shopName":"Clay Studio",…,"categories":["ceramics"]}` |
| 2 | POST `/api/listings` Glazed tea mug, sellerId 1 | 201, id 1 | ✅ 201 `{"id":1,"name":"Glazed tea mug",…,"sellerId":1}` |
| 3 | GET `/api/profiles/search?tag=CeRaMiCs` (mixed case) | 200, Clay Studio | ✅ 200, 1 result |
| 4 | GET `/api/listings/search?tag=DRINKWARE` (mixed case) | 200, mug | ✅ 200, 1 result |
| 5 | GET `/api/listings/search?tag=nothing` | 200 `[]` | ✅ 200 `[]` |
| 6 | GET `/api/listings/by-owner/1` (existing owner) | 200, mug | ✅ 200, 1 result |
| 7 | GET `/api/listings/by-owner/999` (unknown owner) | 404 | ✅ 404 |
| 8 | GET `/api/profiles`, `/api/profiles/1`, `/api/listings`, `/api/listings/1` | 200, DTO fields only | ✅ 200. The response has only the DTO fields (no entity internals, owner shown as `sellerId`). |
| 9 | GET `/api/profiles/999`, `/api/listings/999` (missing record) | 404 | ✅ 404 |
| 10 | GET `/api/profiles/abc` | 400 | ✅ 400 |
| 11 | POST profile with `CLAY@example.test` (duplicate email, different case) | 409 | ✅ 409 |
| 12 | POST profile with blank name, bad email, empty categories | 400 | ✅ 400 |
| 13 | POST listing `{"name":"Bad"}` (missing fields) | 400 | ✅ 400 |
| 14 | POST listing with sellerId 999 | 404 | ✅ 404 |
| 15 | GET `/api/listings/search` (no tag) | 400 | ✅ 400 |
| 16 | PATCH profile 1 `{"description":…}` only | 200, other fields kept | ✅ 200. shopName, email, and categories were unchanged. |
| 17 | PATCH profile 1 `{"shopName":null}` | 200, nothing changes | ✅ 200, shopName is still "Clay Studio" |
| 18 | PATCH profile 1 `{"shopName":"  "}` | 400 | ✅ 400 |
| 19 | PUT profile 1 with the full state, categories `["ceramics","Pottery"]` | 200, replaced, tags lower-cased | ✅ 200, `"categories":["pottery","ceramics"]`, id still 1 |
| 20 | PUT profile 1 `{"shopName":…}` only (incomplete) | 400 | ✅ 400 |
| 21 | PATCH profile 2 email → `Clay@Example.test` | 409 | ✅ 409 |
| 22 | PATCH listing 1 `{"tags":["drinkware","Tea"]}` | 200, only tags change | ✅ 200, `["drinkware","tea"]`, name and description kept |
| 23 | PUT listing 1 with the full state | 200 | ✅ 200, id still 1 |
| 24 | PUT listing 1 with sellerId 999 | 404 | ✅ 404 |
| 25 | **Restart** the app, then GET `/api/profiles` and `/api/listings` | Records still there | ✅ Both profiles and the updated listing were returned after the restart. |

## Out of scope (later labs)

Prices, inventory, carts, orders and checkout, authentication, pagination, and a global error handler.
