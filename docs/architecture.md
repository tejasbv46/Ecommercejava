# Architecture and workflow notes

## Layer responsibilities

- **Controller:** maps a route to a service call, binds/validates input, and chooses an HTTP status. It does not calculate prices or alter inventory.
- **Service:** owns business decisions and transaction boundaries. Checkout, payment state changes, and cancellations are atomic service operations.
- **Repository:** declares persistence queries. Checkout-specific methods use pessimistic row locks; products also carry an optimistic `@Version` field.
- **Entity:** persistent data and small state methods. Entities are not serialized as API output.
- **DTO / view mapper:** limits request fields and returns intentional, safe response shapes. Password hashes and persistence relationships never leave the backend.

Spring annotations used in this project:

- `@RestController` exposes JSON endpoints.
- `@Service` marks a business service managed by Spring.
- `@Entity`, `@ManyToOne`, `@OneToMany`, `@ManyToMany`, and `@OneToOne` map Java objects and relationships to database tables.
- `@Transactional` wraps a service method in a database transaction. A thrown exception rolls back the order, payment, and stock changes together.
- `@Valid` applies Jakarta Bean Validation constraints to incoming DTOs.
- `@RestControllerAdvice` turns validation and service exceptions into consistent API errors.
- `@Lock(PESSIMISTIC_WRITE)` asks the database to lock selected rows until transaction completion.

## Cart and checkout example

Suppose a product costs `₹400`, is discounted to `₹320`, has 3 units available, and a customer adds 2. The cart displays `₹640`; neither the browser nor a request body can override `₹320`. At checkout, the backend reloads the cart and address, locks the account/cart/product rows, checks that the product is ACTIVE with at least 2 units, and reserves 2 units. The order stores quantity 2 and unit price `₹320`, even if the admin later changes the product to `₹380`.

The customer row lock serializes checkouts for a customer while their idempotency key is checked. A unique `(owner_id, idempotency_key)` constraint remains the final guard. Product rows are locked in deterministic ID order before stock is checked and updated. If any insert or validation fails after reservation, `@Transactional` rolls the stock update back. This prevents negative inventory and two simultaneous checkouts from both consuming the last unit.

## Payment and cancellation

Checkout creates `PENDING` order and payment records. Inventory is reserved at this point. The mock processor takes an explicit sandbox outcome. `SUCCESS` stores payment success, confirms the order, and removes only purchased products from the cart. `FAILED` stores failure, cancels the pending order, and restores stock. A retry locks the payment row and sees a non-pending state, so it returns the saved result without doing the work again.

The order cancellation path takes the same payment row lock used by callbacks. Pending and confirmed orders can be cancelled; shipped/processing/delivered/cancelled orders cannot. Cancellation releases the snapshot quantities once and changes a successful mock payment to `REFUNDED`. A real processor must perform the refund at its provider and verify that result server-side.

## Future real sandbox integration

Keep provider secrets only in server environment/secret storage. On checkout, create a provider checkout session from the server-calculated amount and an idempotency key. Return the provider session URL/client token—not card details—to the browser. Verify signed provider webhooks with the provider SDK or retrieve the payment server-to-server before setting the payment/order state. Deduplicate provider event IDs in a database table. Never accept a `SUCCESS` field from a browser as settlement proof and never store PAN/CVV.
