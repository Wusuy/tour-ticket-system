# Tour Ticket System

## Project Introduction

Tour Ticket System is a monolithic Spring Boot project for scenic ticket reservation and verification.

Current repository status: **Phase 4 - async order creation with Kafka and compensation**.

Implemented in this phase:

- User login (database based)
- JWT authentication (without Spring Security)
- Scenic list query
- Ticket list and detail query
- Basic order creation
- My order list and detail query
- Mock payment
- Basic ticket verification
- Redis stock key design and centralized key utility
- Stock preload from MySQL to Redis
- Lua atomic pre-check and pre-deduction before DB order creation
- Redis rollback when DB order creation fails
- Kafka async order creation message flow
- Producer send-failure compensation
- Consumer DB-failure compensation
- Consumer idempotency by requestId and orderNo

Not implemented in this phase:

- Redisson lock
- Caffeine/Canal/Quartz advanced capabilities

## Phase 4 Kafka Design

- Topic: `order-create-topic`
- Topic constant: `src/main/java/com/shuxia/tourticketsystem/constant/KafkaTopicConstants.java`

### OrderCreateMessage fields

- `requestId` (unique, idempotency key)
- `orderNo` (business order number)
- `userId`
- `ticketId`
- `quantity`
- `totalAmount`
- `createTime`

### /api/order/create new semantics

`POST /api/order/create` now means:

1. Redis pre-check and pre-deduction succeeds
2. Order message is sent to Kafka
3. Interface returns quickly with `PROCESSING`
4. Consumer creates final order and deducts DB stock asynchronously

Example response data fields:

- `orderNo`
- `ticketId`
- `quantity`
- `totalAmount`
- `status=PROCESSING`
- `message=Order accepted and processing`

Final order status should be checked by `GET /api/order/{orderNo}`.

### Compensation strategy

- Send failure: rollback Redis stock and user marker immediately
- Consumer DB failure: rollback Redis stock and user marker in consumer flow
- Rollback idempotency: requestId-based compensation marker in Redis

## Tech Stack

- Spring Boot 3
- Java 17
- Maven
- MySQL
- Redis (reserved for later phases)
- MyBatis-Plus
- JWT

## Database Initialization

SQL script:

- `src/main/resources/db/init_phase2.sql`

This script creates the following tables:

- `user`
- `scenic`
- `ticket`
- `ticket_order`
- `ticket_verify_record`

It also inserts sample data:

- 1 test user: `test` / `123456`
- 2 scenic spots
- 4 tickets

## Run Locally

1. Prepare MySQL and create/initialize schema with `init_phase2.sql`.
2. Ensure `application.yml` datasource points to your local MySQL.
3. Start application.

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

## API Quick Verification

### 1) Health

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/health" | ConvertTo-Json -Depth 5
```

### 2) Login

```powershell
$loginBody = @{ username = "test"; password = "123456" } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body $loginBody
$token = $loginResp.data.token
$headers = @{ Authorization = "Bearer $token" }
```

### 3) Scenic and Ticket

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/scenic/list" | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/ticket/list?scenicId=1" | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/ticket/1" | ConvertTo-Json -Depth 5
```

### 4) Create Order

```powershell
$createBody = @{ ticketId = 1; quantity = 1 } | ConvertTo-Json
$createResp = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $createBody
$orderNo = $createResp.data.orderNo
```

## Phase 3 Stock Control

### Redis key design

- `ticket:stock:{ticketId}`: string, current available stock
- `ticket:order:user:{ticketId}`: set, user IDs that have consumed purchase qualification

Key generation utility:

- `src/main/java/com/shuxia/tourticketsystem/utils/RedisKeyUtil.java`

Lua script location:

- `src/main/resources/lua/order_precheck.lua`

Lua return mapping:

- `1` -> success
- `0` -> Insufficient stock
- `-1` -> Duplicate order not allowed
- `-2` -> Stock not preloaded

### Phase 3 APIs

```text
POST /api/stock/preload/all
GET  /api/stock/{ticketId}
POST /api/order/create   (already switched to Redis precheck -> DB)
```

### Verification flow (Phase 3)

#### 1) Preload all stocks

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/stock/preload/all" | ConvertTo-Json -Depth 5
```

#### 2) Check Redis stock for one ticket

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
```

#### 3) Login and create order, then check stock again

```powershell
$loginBody = @{ username = "test"; password = "123456" } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body $loginBody
$token = $loginResp.data.token
$headers = @{ Authorization = "Bearer $token" }

$createBody = @{ ticketId = 1; quantity = 1 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $createBody | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
```

## Phase 4 Async Verification

### 1) Start dependencies (Redis + Kafka)

```powershell
docker compose up -d
```

### 2) Preload stock and place order

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/stock/preload/all" | ConvertTo-Json -Depth 5
$createBody = @{ ticketId = 1; quantity = 1 } | ConvertTo-Json
$createResp = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $createBody
$orderNo = $createResp.data.orderNo
$createResp | ConvertTo-Json -Depth 5
```

Expected: immediate `PROCESSING` response.

### 3) Query final order result

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/order/$orderNo" -Headers $headers | ConvertTo-Json -Depth 5
```

Expected: once consumed, order exists with `PENDING_PAYMENT`.

### 4) Verify idempotent consumption

Resend same message key/payload in Kafka (same `requestId`/`orderNo`) and confirm only one DB record exists.

### 5) Verify send failure compensation

Stop Kafka broker, place order, and confirm API fails and Redis stock is restored:

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
```

### 6) Verify consumer DB failure compensation

Create a temporary Redis/DB stock mismatch (Redis has stock, DB has 0), send order, then confirm Redis stock is rolled back after consumer failure handling.

#### 4) Duplicate order interception (same user + same ticket)

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $createBody | ConvertTo-Json -Depth 5
```

Expected: fail with duplicate order message.

#### 5) Insufficient stock interception

```powershell
$bigBody = @{ ticketId = 1; quantity = 99999 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $bigBody | ConvertTo-Json -Depth 5
```

Expected: fail with insufficient stock message.

#### 6) Rollback verification when DB creation fails

Use this deterministic test path:

1. Set MySQL stock to 0 for ticket 1.
2. Manually set Redis stock for ticket 1 to 1 (simulate inconsistency).
3. Call create order with quantity 1.
4. Confirm request fails on DB deduction and Redis stock is rolled back to 1.

Example SQL:

```sql
update ticket set available_stock = 0 where id = 1;
```

Example Redis:

```powershell
redis-cli set ticket:stock:1 1
redis-cli del ticket:order:user:1
```

Create order and recheck stock:

```powershell
$rollbackBody = @{ ticketId = 1; quantity = 1 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $rollbackBody | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
```

### 5) Query My Orders and Detail

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/order/my" -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/order/$orderNo" -Headers $headers | ConvertTo-Json -Depth 5
```

### 6) Mock Pay

```powershell
$payBody = @{ orderNo = $orderNo } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/pay" -Headers $headers -ContentType "application/json" -Body $payBody | ConvertTo-Json -Depth 5
```

### 7) Verify Ticket

```powershell
$verifyBody = @{ orderNo = $orderNo } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/verify/check" -Headers $headers -ContentType "application/json" -Body $verifyBody | ConvertTo-Json -Depth 5
```

### 8) Repeat Verify (should fail)

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/verify/check" -Headers $headers -ContentType "application/json" -Body $verifyBody | ConvertTo-Json -Depth 5
```

