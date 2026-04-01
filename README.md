# Tour Ticket System

## Project Introduction

Tour Ticket System is a monolithic Spring Boot project for scenic ticket reservation and verification.

Current repository status: **Phase 5 - order lifecycle consistency enhancement**.

Implemented core capabilities:

- Login + JWT auth
- Scenic and ticket query
- Redis + Lua pre-check and stock pre-deduction
- Kafka async order creation and compensation
- Payment and verify flow
- Timeout close with inventory rollback
- Optimistic transition checks on pay/close/verify
- Base cache consistency strategy (update DB then delete cache)

Not implemented in current phase:

- Redisson lock
- Canal / Caffeine / Quartz advanced capabilities

## Tech Stack

- Spring Boot 3
- Java 17
- Maven
- MySQL
- Redis
- Kafka
- MyBatis-Plus
- JWT

## Database Initialization

SQL script:

- `src/main/resources/db/init_phase2.sql`

Creates tables:

- `user`
- `scenic`
- `ticket`
- `ticket_order`
- `ticket_verify_record`

Sample data:

- user: `test` / `123456`
- 2 scenic spots
- 4 tickets

## Key Design

Stock and order reservation keys:

- `ticket:stock:{ticketId}`
- `ticket:order:user:{ticketId}`

Compensation marker key:

- `ticket:order:compensated:{requestId}`

Cache keys (reserved and used by invalidation service):

- `scenic:detail:{scenicId}`
- `ticket:detail:{ticketId}`
- `ticket:list:scenic:{scenicId}`

Key utility class:

- `src/main/java/com/shuxia/tourticketsystem/utils/RedisKeyUtil.java`

## Kafka Design (Phase 4+)

- Topic: `order-create-topic`
- Topic constants: `src/main/java/com/shuxia/tourticketsystem/constant/KafkaTopicConstants.java`

Message object: `OrderCreateMessage`

- `requestId`
- `orderNo`
- `userId`
- `ticketId`
- `quantity`
- `totalAmount`
- `createTime`

## Timeout Close (Phase 5)

- Config: `order.timeout-minutes` (default `15`)
- Scan interval: `order.timeout-scan-interval-ms` (default `60000`)
- Job: `src/main/java/com/shuxia/tourticketsystem/job/OrderTimeoutCloseJob.java`

Close action includes:

1. `PENDING_PAYMENT -> CLOSED`
2. Restore DB stock (`ticket.available_stock`)
3. Restore Redis stock
4. Remove user mark from Redis set
5. Invalidate related ticket caches

Manual verification endpoint (dev use):

- `POST /api/order/close/timeout/run`

## Cache Consistency Strategy

- Encapsulated in `CacheService`
- Rule: **update DB first, then delete cache**
- Reserved extension point for Kafka retry delete / Canal fallback

## Run Locally

```powershell
docker compose up -d
```

```powershell
cd D:\work\software\project\tour-ticket-system
.\mvnw.cmd spring-boot:run
```

## Quick Verification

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

### 3) Preload stock and check Redis stock

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/stock/preload/all" | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
```

### 4) Create order (async accepted)

```powershell
$createBody = @{ ticketId = 1; quantity = 1 } | ConvertTo-Json
$createResp = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/create" -Headers $headers -ContentType "application/json" -Body $createBody
$createResp | ConvertTo-Json -Depth 5
$orderNo = $createResp.data.orderNo
```

Expected: `status=PROCESSING`, `message=Order accepted and processing`.

### 5) Query final order

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/order/$orderNo" -Headers $headers | ConvertTo-Json -Depth 5
```

### 6) Trigger timeout close once (dev)

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/close/timeout/run" -Headers $headers | ConvertTo-Json -Depth 5
```

### 7) Verify timeout close effects

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/order/$orderNo" -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/stock/1" | ConvertTo-Json -Depth 5
redis-cli sismember ticket:order:user:1 1
```

Expected:

- order becomes `CLOSED`
- Redis stock is restored
- user mark returns `0`

### 8) Verify closed order cannot be paid

```powershell
$payBody = @{ orderNo = $orderNo } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order/pay" -Headers $headers -ContentType "application/json" -Body $payBody | ConvertTo-Json -Depth 5
```

### 9) Verify repeat or invalid verify is blocked

```powershell
$verifyBody = @{ orderNo = $orderNo } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/verify/check" -Headers $headers -ContentType "application/json" -Body $verifyBody | ConvertTo-Json -Depth 5
```

