# Common Thread by Tejas BV — Full Stack Commerce

A portfolio scale e-commerce modular monolith founded by **Tejas BV**, built with Java and Spring Boot, React, and MySQL. It includes customer accounts, an admin store studio, 178 seeded products across 10 categories (Nike, Adidas, Puma, Zara, H&M, Apple, Samsung, Rolex, and more) priced in Indian Rupees (INR / ₹), continuous category browsing, inventory-aware carts, order history, and a **Razorpay Test Mode + HMAC-SHA256 verified UPI/Card gateway** (with built-in sandbox fallback when API keys are omitted). It never stores card numbers or CVVs.

## Run the complete app

You need Docker Desktop running. From the repository root in Windows PowerShell:

```powershell
Copy-Item .env.example .env
notepad .env
docker compose up --build
```

Edit `.env` first: replace every placeholder with local values. Use different long values for `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, and `JWT_SECRET`; make the admin password strong. `.env` is ignored by Git. Do not reuse these local values in production.

Open [http://localhost:5173](http://localhost:5173). The REST API is at [http://localhost:8081/api](http://localhost:8081/api), and its health check is [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health). Docker maps the API to host port 8081 because 8080 is already occupied on this Windows machine. On first startup, the backend creates the admin from `ADMIN_EMAIL` and `ADMIN_PASSWORD` (defaulting `ADMIN_NAME` to `Tejas BV`), creates the CUSTOMER and ADMIN roles, and seeds 178 distinct products across 10 categories in INR (₹). Product photos are stored in a separate persistent Docker volume.

Stop the containers with `Ctrl+C`, or run `docker compose down`. MySQL data remains in the `mysql-data` volume when containers stop. `docker compose down -v` removes that volume and permanently deletes local database data.

## Current stack

Versions below were checked on **December 10, 2026**. We target current supported release lines, using LTS for Java, Node.js, and MySQL so the project stays usable beyond a short release window.

| Area | Version / choice |
|---|---|
| Java | Java 25 LTS (current 25.0.5 update line) |
| Backend | Spring Boot 4.2.0, Spring Security, Spring Data JPA, Hibernate, Jakarta Validation |
| Build | Apache Maven 3.10.2 |
| Database | MySQL Community 9.7.4.1 LTS |
| Frontend | React 19.3.1, React Router 7.18.7, Axios 1.22.0 |
| Frontend build | Node.js 26 LTS, Vite 8.4.2, `@vitejs/plugin-react` 6.3.1 |
| Deployment | Docker Compose, Nginx |
| Payments | Backend simulated outcomes only; no real payment processor |

Spring Boot manages the compatible Spring, Hibernate, validation, security, and JDBC versions in `backend/pom.xml`. Do not add overrides without checking the Spring Boot 4.2 dependency management list.

## Architecture

This is one deployable **modular monolith**. The React single page app talks to a REST API. Nginx serves the built frontend and forwards `/api` and `/uploads` requests to Spring Boot. Spring services own pricing, checkout, inventory, and payment state. MySQL persists business data; Flyway applies the schema before Hibernate validates it.

```mermaid
flowchart LR
  Shopper[Customer or admin browser] --> Web[React 19 storefront]
  Web -->|REST + JWT| Proxy[Nginx reverse proxy]
  Proxy -->|/api| API[Spring Boot 4.2 REST API]
  Proxy -->|/uploads| Files[Product image volume]
  API --> Security[Spring Security + JWT]
  API --> Controllers[REST controllers]
  Controllers --> Services[Transactional services]
  Services --> Repos[Spring Data JPA repositories]
  Services --> Mock[Mock payment service]
  Repos --> DB[(MySQL 9.7 LTS)]
  Mock --> DB
```

The main backend packages are `api` (request/response DTOs and errors), `config` (security, upload paths and seed data), `controller` (HTTP mapping), `domain` (JPA entities and enums), `repository` (database queries and locking), `security` (auth rate limiter), and `service` (business rules). Controllers validate and delegate; they do not contain checkout or price logic. JPA entities are never returned directly to React.

### End-to-end shopping flow

1. Registration hashes the password with BCrypt and creates a customer cart. Login issues a signed, time limited JWT. The browser sends it as `Authorization: Bearer …`.
2. Product browsing is public. A customer’s cart and saved addresses are scoped to the authenticated account. Cart totals are recalculated from current product prices by the backend.
3. Checkout requires a saved address and an `Idempotency-Key`. In one database transaction the backend locks the account and cart, locks product rows in ID order, rechecks status and stock, reserves stock, and records an order with a delivery address and item price/name snapshots. It creates one pending mock payment for that order.
4. The sandbox screen asks the backend mock service to simulate `SUCCESS`, `FAILED`, or `PENDING`. Success confirms the order and removes purchased items from the cart. Failure cancels the pending order and releases the reserved stock. A repeated payment callback sees the saved payment state and does not repeat these changes.
5. Customers can inspect their own orders and cancel orders that are still pending or confirmed. Cancellation locks the payment record, restores inventory once, and marks a successful mock payment as refunded. Admins can move a paid order through `CONFIRMED → PROCESSING → SHIPPED → DELIVERED`.

No frontend price or payment status is authoritative. The payment screen selects a **test scenario** for a mock gateway; in a real integration the server would verify a provider signature or query the provider API before changing order state.

## Database and relationships

The initial schema is the versioned migration at [`backend/src/main/resources/db/migration/V1__create_shop_schema.sql`](backend/src/main/resources/db/migration/V1__create_shop_schema.sql). Primary and foreign keys use UUIDs. Money uses `DECIMAL(12,2)` / Java `BigDecimal`; product stock and order quantities have database checks. Unique constraints protect emails, category names, order numbers, per-customer idempotency keys, one cart per customer, one cart line per product, and one payment per order.

```mermaid
erDiagram
  USERS ||--o{ USER_ROLES : assigned
  ROLES ||--o{ USER_ROLES : includes
  USERS ||--|| CARTS : owns
  CARTS ||--o{ CART_ITEMS : contains
  PRODUCTS ||--o{ CART_ITEMS : selected
  CATEGORIES ||--o{ PRODUCTS : groups
  USERS ||--o{ ADDRESSES : saves
  USERS ||--o{ ORDERS : places
  ORDERS ||--|{ ORDER_ITEMS : snapshots
  ORDERS ||--|| PAYMENTS : paid_by
  USERS {
    binary16 id PK
    varchar email UK
    varchar password_hash
  }
  ROLES {
    binary16 id PK
    varchar name UK
  }
  USER_ROLES {
    binary16 user_id FK
    binary16 role_id FK
  }
  CATEGORIES {
    binary16 id PK
    varchar name UK
  }
  PRODUCTS {
    binary16 id PK
    decimal price
    decimal discount_price
    int stock
    binary16 category_id FK
  }
  CARTS {
    binary16 id PK
    binary16 owner_id FK_UK
  }
  CART_ITEMS {
    binary16 id PK
    binary16 cart_id FK
    binary16 product_id FK
    int quantity
  }
  ADDRESSES {
    binary16 id PK
    binary16 owner_id FK
    varchar line1
  }
  ORDERS {
    binary16 id PK
    varchar order_number UK
    varchar idempotency_key
    decimal total
    varchar address_snapshot
    varchar status
  }
  ORDER_ITEMS {
    binary16 id PK
    binary16 order_id FK
    binary16 product_id_snapshot
    varchar product_name_snapshot
    decimal unit_price_snapshot
  }
  PAYMENTS {
    binary16 id PK
    binary16 order_id FK_UK
    varchar reference UK
    varchar status
  }
```

`USERS` and `ROLES` are many-to-many through `USER_ROLES`; today each account receives one role, while the join table supports later expansion. A customer has one cart and many addresses/orders. A category has many products. A cart and order have many lines. An order has one payment. Order lines deliberately keep product ID, product name, and unit price as purchase time snapshots, with no foreign key to the mutable product row.

## REST API

All JSON request bodies are validated. Protected routes require a JWT; `/api/admin/**` and product/category writes require the ADMIN role. Errors return a stable JSON shape with `status`, `message`, `path`, `timestamp`, and field validation details when relevant.

| Method and route | Purpose | Access |
|---|---|---|
| `POST /api/auth/register` | Create a customer and return a JWT | Public |
| `POST /api/auth/login` | Verify credentials and return a JWT | Public |
| `GET /api/profile` | Current user profile | Customer/admin |
| `GET /api/products?q=&categoryId=&minPrice=&maxPrice=&page=&size=&sort=&direction=` | Search/filter/sort/page products | Public |
| `GET /api/products/{id}` | Product detail | Public |
| `POST /api/products`, `PUT /api/products/{id}`, `DELETE /api/products/{id}` | Create/update/soft retire product; `DELETE` makes it inactive | Admin |
| `POST /api/admin/products/{id}/image` | Upload PNG, JPEG, or WebP up to 5 MB | Admin |
| `GET /api/categories` | List categories | Public |
| `POST /api/categories`, `PUT /api/categories/{id}`, `DELETE /api/categories/{id}` | Category management | Admin |
| `GET /api/cart` | Current customer cart and server calculated totals | Customer |
| `POST /api/cart/items` | Add `{ "productId": "…", "quantity": 1 }` | Customer |
| `PUT /api/cart/items/{itemId}` | Set `{ "quantity": 2 }`; zero removes | Customer |
| `DELETE /api/cart/items/{itemId}`, `DELETE /api/cart` | Remove line or clear cart | Customer |
| `GET /api/addresses`, `POST /api/addresses`, `DELETE /api/addresses/{id}` | Manage own addresses | Customer |
| `POST /api/orders/checkout` | Create order/payment from `{ "addressId": "…" }`; requires `Idempotency-Key` header | Customer |
| `GET /api/orders`, `GET /api/orders/{id}`, `PATCH /api/orders/{id}/cancel` | Own order history/details/cancel | Customer |
| `POST /api/payments/initiate` | Return the already-created payment for `{ "orderId": "…" }` | Customer |
| `POST /api/payments/{id}/gateway-order` | Create a Razorpay or signed sandbox gateway order in paise/INR | Customer (owner only) |
| `POST /api/payments/{id}/verify` | Verify HMAC-SHA256 payment signature and confirm order | Customer (owner only) |
| `POST /api/payments/{id}/fail` | Record declined gateway attempt and release reserved stock | Customer (owner only) |
| `POST /api/payments/webhook/razorpay` | Signed Razorpay webhook (`X-Razorpay-Signature` HMAC-SHA256) | Webhook (HMAC signed) |
| `POST /api/payments/{id}/mock-process` | Legacy sandbox callback: `{ "outcome": "SUCCESS" }`, `FAILED`, or `PENDING` | Customer (owner only) |
| `GET /api/payments/{id}` | Own payment status | Customer |
| `GET /api/admin/orders`, `PATCH /api/admin/orders/{id}/status` | Review orders and advance valid fulfilment steps | Admin |
| `GET /api/admin/customers`, `GET /api/admin/dashboard` | Customer list and sales/count summary | Admin |

Checkout request example:

```http
POST /api/orders/checkout
Authorization: Bearer <jwt>
Idempotency-Key: 7df2e94a-35e6-47b0-b858-2c55b5bdad8b
Content-Type: application/json

{"addressId":"<saved-address-uuid>"}
```

Payment simulation example:

```http
POST /api/payments/<payment-uuid>/mock-process
Authorization: Bearer <jwt>
Content-Type: application/json

{"outcome":"SUCCESS"}
```

The Postman collection is in [`docs/postman_collection.json`](docs/postman_collection.json). Import it into Postman, set `baseUrl` to `http://localhost:8081`, register/login, then save returned identifiers in the collection variables.

## Test and run without Docker

The backend integration suite uses an isolated H2 in-memory database, so tests do not need a running MySQL service. Use Java 25 and Maven 3.10.2:

```powershell
Set-Location .\backend
mvn test
```

To run the React checks/build:

```powershell
Set-Location .\frontend
npm install
npm run build
```

For local app development, start MySQL 9.7 first, then open two PowerShell terminals from the repository root. In the backend terminal set the same environment values used in `.env` (PowerShell example):

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/shop?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:SPRING_DATASOURCE_USERNAME = 'shop'
$env:SPRING_DATASOURCE_PASSWORD = '<your-local-db-password>'
$env:JWT_SECRET = '<at-least-32-random-characters>'
$env:ADMIN_EMAIL = 'admin@example.com'
$env:ADMIN_PASSWORD = '<your-strong-admin-password>'
Set-Location .\backend
mvn spring-boot:run
```

In the other terminal:

```powershell
Set-Location .\frontend
npm install
npm run dev
```

The checked-in Docker path is the easiest complete setup because this Windows session currently has no Java 25 or Node 26 installed and its Docker engine is stopped. MySQL 8.0.45 exists locally, but this project targets MySQL 9.7 LTS. Docker Desktop must be running before Compose can build and launch the app.

## Security and operational notes

- Registration always assigns CUSTOMER; the client cannot request ADMIN. Admin comes from the protected startup environment setting.
- BCrypt hashes passwords. JWTs are HMAC-signed, expire after 12 hours, and are validated on each protected request. Change the signing secret before running outside a local demo.
- Cart and order lookups are scoped to the authenticated user, including payment and address ownership checks, to prevent IDOR access.
- Prices and totals are loaded and calculated on the server with `BigDecimal`. The frontend cannot submit an authoritative price.
- Checkout reserves inventory while holding MySQL row locks. An optimistic version column also protects product edits. The database checks stock and quantities; transaction rollback undoes both stock and order writes on failure.
- Checkout uses a per-customer idempotency key protected by a customer row lock and a unique database constraint. The payment callback locks one payment row and acts only while it is PENDING.
- The local auth limiter allows 15 login/register attempts per IP per minute in each API process. For multiple production instances use a shared rate limiter at an API gateway or Redis.
- Product uploads have a 5 MB limit, accept PNG/JPEG/WebP file signatures, use generated filenames, and are only writable by admins. The Docker volume persists images.
- Flyway owns schema changes; Hibernate validates the schema at startup. Add a new numbered migration for future schema changes. Back up the MySQL volume before production upgrades.
- The Compose defaults are for local demonstration only. A public deployment also needs HTTPS, managed secret storage, restricted CORS, backups, monitoring, and an external persistent image store.

## Folder map

```text
backend/                 Spring Boot API, domain, services, tests and Dockerfile
  src/main/java/...      api, config, controller, domain, repository, security, service
  src/main/resources/    application config and Flyway migrations
frontend/                React storefront, admin screens, styles and Dockerfile
docs/                    API workflow and importable Postman requests
docker-compose.yml       MySQL, API and Nginx frontend services
.env.example             local environment variable template (copy to ignored .env)
```

## Interview walkthrough

**Why a modular monolith?** One deployable app keeps early development and transactions simple while packages preserve clear boundaries. Service extraction can happen later if load or team ownership justifies it.

**How do we avoid overselling?** Checkout gathers item IDs, locks matching product rows in deterministic order, checks current stock, and reserves quantity in one transaction. Two checkouts cannot both observe and consume the same final unit.

**How do we recover failed payment?** Checkout reserves stock with the pending order. A failed mock result cancels that order and restores quantities in the same transaction. Retried callbacks lock the payment and see it is already FAILED, so inventory is not restored again.

**Why snapshot order lines and addresses?** Products, saved addresses, and profile data can change after purchase. Order lines and delivery address retain what the customer agreed to at checkout.

**How would a sandbox provider replace the mock?** The backend would create a provider checkout/session with the server-calculated amount, redirect the browser to the provider, then verify a signed webhook (or query the provider) before changing `Payment` and `Order`. Never accept a browser claim as proof of settlement and never store card data.

## GitHub and next improvements

Founded by **Tejas BV**. Create a GitHub repository, add it as `origin`, review `.env` is absent from `git status`, then push the main branch. Do not push local credentials. This app is intentionally a modular monolith; later improvements can add coupons, reviews, persistent email notifications, an object store, CI deployment, and a real provider sandbox after its backend verification flow is implemented.
