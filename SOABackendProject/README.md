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
| ManufacturerService | 8084 | Manufacturer profiles and medicine records |
| PaymentService | 8085 | Simulated payment records |
| DeliveryService | 8086 | Delivery partner profiles, assignment, and status |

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

## Docker Compose

Docker Desktop with Docker Compose v2 is required. Copy `.env.example` to `.env` and set strong, private values for `DB_PASSWORD`, `JWT_SECRET`, and `ADMIN_PASSWORD`. Never commit `.env`. Use the same `JWT_SECRET` for all services that validate tokens.

Start the full local stack, including PostgreSQL and its six service databases:

```powershell
Copy-Item .env.example .env
# Edit .env and replace the example secrets before continuing.
docker compose --profile local-db up -d --build
docker compose ps
docker compose logs -f api-gateway
```

The PostgreSQL container initializes `UserService`, `MedicineService`, `OrderService`, `ManufacturerService`, `PaymentService`, and `DeliveryService` on its first start. Hibernate creates or updates each service's tables from its entities. The database data is stored in the `postgres-data` volume. The Gateway is available at `http://localhost:2026`; Eureka is available on localhost at `http://localhost:8761`. PostgreSQL is published on host port `5433` by default (change `POSTGRES_HOST_PORT` if needed); other service ports are only exposed inside the Compose network.

To stop containers without deleting the database volume:

```powershell
docker compose --profile local-db down
```

Do not run `docker compose down -v` unless you intend to delete the local PostgreSQL data.

## AWS deployment with EC2, ECR, and RDS

The following is a simple single-EC2 Compose deployment. For production traffic, put an HTTPS Application Load Balancer in front of the Gateway and consider ECS/Fargate for running multiple service instances.

1. In AWS, create a private PostgreSQL RDS instance. Allow inbound TCP `5432` to its security group only from the EC2 security group. Create the six service databases listed above in RDS using pgAdmin or `psql`; do not expose the database publicly.
2. Launch an EC2 Linux instance. Install Docker Engine and Compose v2. Attach an instance role that can pull from ECR. Configure its security group to allow SSH only from your IP and Gateway traffic only from your chosen client/ALB; do not open service ports or `5432` publicly.
3. On the development computer, install/configure AWS CLI and Docker, set `AWS_REGION` and `AWS_ACCOUNT_ID`, then create eight private ECR repositories:

```powershell
$env:AWS_REGION = "ap-south-1"
$env:AWS_ACCOUNT_ID = (aws sts get-caller-identity --query Account --output text)
$env:ECR_REGISTRY = "$($env:AWS_ACCOUNT_ID).dkr.ecr.$($env:AWS_REGION).amazonaws.com"
$repositories = @("eureka-server", "api-gateway", "userservice", "medicineservice", "orderservice", "manufacturerservice", "paymentservice", "deliveryservice")
foreach ($repository in $repositories) {
    aws ecr create-repository --repository-name "apothecary-express/$repository" --region $env:AWS_REGION
}
aws ecr get-login-password --region $env:AWS_REGION | docker login --username AWS --password-stdin $env:ECR_REGISTRY
```

4. In `.env`, set `ECR_REGISTRY` to the registry value above, `IMAGE_TAG` to a release tag, `DB_HOST` to the RDS endpoint (hostname only, no protocol or port), `DB_USERNAME` and `DB_PASSWORD` to the RDS credentials, `GATEWAY_BIND=0.0.0.0`, and strong `JWT_SECRET` and `ADMIN_PASSWORD` values. Build and push:

```powershell
docker compose build --push
```

5. Copy `compose.yaml` and the private `.env` to the EC2 instance using a secure method (prefer AWS Systems Manager Parameter Store/Secrets Manager for secrets). On EC2, use the same release tag, then run:

```bash
docker compose pull
docker compose up -d --no-build
docker compose ps
docker compose logs -f api-gateway
```

The Compose file does not start its local PostgreSQL service unless `--profile local-db` is supplied, so the AWS services connect to RDS using `DB_HOST`. Use the EC2 public DNS/IP or the ALB URL on port `2026` to reach the Gateway. Keep Eureka (`8761`) and all individual service ports private. Back up RDS and rotate secrets through AWS-managed secret storage.

## Tests

Run the inventory and order integration-focused tests:

```powershell
Set-Location .\MedicineService
.\mvnw.cmd -Dtest=MedicineServiceInventoryTests test

Set-Location ..\OrderService
.\mvnw.cmd -Dtest=OrderServiceWorkflowTests test
```
