# Apothecary Express Backend

This repository contains the backend microservices for the Apothecary Express medicine catalog and order workflow.

## Services

| Service | Port | Responsibility |
|---|---:|---|
| Eureka Server | 8761 | Service registration and discovery |
| API Gateway | 2026 | Routes public API requests to services |
| MedicineService | 8081 | Catalog, inventory, and atomic stock reservations |
| OrderService | 8082 | Places, lists, and tracks customer orders |
| UserService | 8083 | Signup, login, JWT issuance, and user profiles |

## PostgreSQL setup

Create a separate empty database for each data-owning service in pgAdmin 4 (right-click **Databases** → **Create** → **Database…**):

| Service | Database |
|---|---|
| UserService | `UserService` |
| MedicineService | `MedicineService` |
| OrderService | `OrderService` |
| ManufacturerService | `ManufacturerService` |
| PaymentService | `PaymentService` |
| DeliveryService | `DeliveryService` |

The PostgreSQL databases must exist before their services start. Each service's `application.properties` points to its database, and its JPA entities are used by Hibernate to create or update the tables on startup (`spring.jpa.hibernate.ddl-auto=update`). Eureka Server and API Gateway do not use service databases. Configure valid PostgreSQL credentials in each service's `application.properties`. Set the same strong `JWT_SECRET` environment variable for the services that validate JWTs.

## Start locally

Start Eureka first, then UserService, MedicineService, OrderService, and finally API-GATEWAY. In separate terminals, run `.\mvnw.cmd spring-boot:run` from each service folder.

Use the gateway at `http://localhost:2026`. The gateway Swagger UI is available at `/swagger-ui/index.html`.

## Main API workflow

1. Sign up and log in using `/api/users/signup` and `/api/users/login`; use the returned JWT as `Authorization: Bearer <token>`.
2. Read the catalog from `GET /api/medicines` and place an order with `POST /api/orders`, using body `{"medicineId": 1, "quantity": 2}`.
3. Include a unique, client-generated `Idempotency-Key` header when creating an order. Reuse that same key when retrying the same request; the service will return the existing order instead of consuming stock twice.
4. Read your orders from `GET /api/orders/me`. An admin can list all orders with `GET /api/orders`.
5. Admins can update order status through `PATCH /api/orders/{id}/status?status=SHIPPED`; supported workflow is `CONFIRMED` to `SHIPPED` to `DELIVERED`. An admin may cancel a confirmed order, which releases its inventory reservation.

Medicine stock reservation uses a database row lock and persists an order-scoped reservation in the same MedicineService transaction. Retrying a reservation for the same order does not decrement stock again.

## Tests

Run the inventory and order integration-focused tests:

```powershell
Set-Location .\MedicineService
.\mvnw.cmd -Dtest=MedicineServiceInventoryTests test

Set-Location ..\OrderService
.\mvnw.cmd -Dtest=OrderServiceWorkflowTests test
```
