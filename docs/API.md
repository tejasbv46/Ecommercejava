# API reference (local)

Base URL for Docker Compose: `http://localhost:8081` (host port 8080 was already occupied). JSON errors have `{ "timestamp", "status", "error", "message", "path", "fields" }`. UUIDs shown below are examples. Use a bearer token from register/login on protected routes.

## Authentication and account

### Register — `POST /api/auth/register`

Public. Body: `{"name":"A Customer","email":"customer@example.test","password":"at-least-10-characters"}`. The password is BCrypt hashed; the response contains `{token,tokenType,expiresAt,user}`. Registration can only assign `CUSTOMER`. Returns `201`; duplicate email returns `409`, invalid fields return `400`.

### Login — `POST /api/auth/login`

Public. Body: `{"email":"customer@example.test","password":"…"}`. Returns `200` with the same token shape. Wrong credentials return `401`. Login and registration are limited to 15 requests per IP per minute in one API process.

### Profile and addresses

- `GET /api/profile` — current customer/admin, returns `{id,name,email,role,createdAt}`.
- `GET /api/addresses` — current account only.
- `POST /api/addresses` — `{recipient,line1,line2?,city,state,postalCode,country}`, returns `201`.
- `DELETE /api/addresses/{id}` — current account only, returns `204`.

Accessing another customer's address ID returns `404`.

## Catalog

### Search — `GET /api/products`

Public query parameters: `q`, `categoryId`, `minPrice`, `maxPrice`, `page` (zero based), `size` (1–100), `sort` (`name`, `price`, `createdAt`), `direction` (`asc`, `desc`). Price filters use the effective current price. Response:

```json
{
  "content": [{
    "id":"uuid", "name":"Studio Headphones", "description":"…",
    "price":128.00, "discountPrice":112.00, "effectivePrice":112.00,
    "brand":"North Audio", "imageUrl":"https://…", "stock":18,
    "status":"ACTIVE", "category":{"id":"uuid","name":"Technology","description":"…"},
    "createdAt":"2026-12-10T00:00:00Z", "updatedAt":"2026-12-10T00:00:00Z"
  }],
  "page":0,"size":12,"totalElements":6,"totalPages":1
}
```

`GET /api/products/{id}` returns one active item. Admin-only `POST /api/products` and `PUT /api/products/{id}` use the same writable fields: `{name,description,price,discountPrice?,brand?,imageUrl?,stock,categoryId,status?}`. The backend rejects a discount above the regular price. `DELETE /api/products/{id}` sets `INACTIVE` so order history still refers to a retained product row. Admins can inspect active and inactive items at `GET /api/admin/products`.

Upload a product image using `POST /api/admin/products/{id}/image` with multipart form field `image`. Only valid PNG, JPEG, or WebP signatures are accepted, up to 5 MB. The returned `imageUrl` is a generated `/uploads/...` path.

### Categories

- `GET /api/categories` — public list.
- `POST /api/categories` — admin body `{name,description?}`, returns `201`.
- `PUT /api/categories/{id}` — admin update.
- `DELETE /api/categories/{id}` — admin delete; returns `409` if products still use it.

## Cart

- `GET /api/cart` — own cart `{items,subtotal,savings,total}`.
- `POST /api/cart/items` — `{productId,quantity}` with quantity 1–20. Current backend price and stock are used; a frontend price field is ignored because no such DTO field exists.
- `PUT /api/cart/items/{itemId}` — `{quantity}` (0 removes the line). Exceeding available stock returns `409`.
- `DELETE /api/cart/items/{itemId}` removes one own line; `DELETE /api/cart` clears the own cart.

Each line includes product ID/name, quantity, current unit price, list price, line total, and available stock. Totals are always calculated on the backend.

## Orders and mock payments

### Checkout — `POST /api/orders/checkout`

Customer-only. Include `Idempotency-Key` (8–100 chars) and body `{"addressId":"saved-address-uuid"}`. Server checks the address owner, reloads all cart/product values, reserves inventory, stores historical item/address snapshots, and creates one pending payment in one transaction. Response is `201` with `{id,paymentId,orderNumber,total,address,status,paymentStatus,paymentReference,items,createdAt}`. Reusing the same key for that customer returns the same order/payment. A product with insufficient stock returns `409`; no partial reservation remains.

`GET /api/orders` returns the signed-in customer's history. `GET /api/orders/{id}` is owner-scoped. Other customers receive `404` rather than learning an order exists. `PATCH /api/orders/{id}/cancel` cancels pending or confirmed orders; it restores inventory once and sets a successful mock payment to `REFUNDED`. Processing/shipped/delivered orders return `409`.

### Payment

- `POST /api/payments/initiate` with `{orderId}` returns that order's existing mock payment (checkout already creates it).
- `POST /api/payments/{id}/mock-process` with `{ "outcome":"SUCCESS" }`, `FAILED`, or `PENDING` simulates a provider response on the backend. This endpoint is strictly a demo switch, not a production payment API.
- `GET /api/payments/{id}` returns only the owning customer's payment.

Payment contains ID, order, generated reference, method `MOCK`, amount, status and timestamps. It has no card number/CVV fields. A repeated callback does not apply inventory/cart changes a second time.

### Admin

- `GET /api/admin/orders` lists orders.
- `PATCH /api/admin/orders/{id}/status` with `{ "status":"PROCESSING" }`; only `CONFIRMED → PROCESSING → SHIPPED → DELIVERED` is accepted.
- `GET /api/admin/customers` returns safe customer profile fields (never password hashes).
- `GET /api/admin/dashboard` returns customer/product/order counts, pending orders, and paid mock sales.

Customer tokens cannot call these routes. Admin tokens are bootstrapped from environment settings, not from the public registration body.
