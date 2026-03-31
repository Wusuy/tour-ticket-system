# Tour Ticket System

## Project Introduction

Tour Ticket System is a monolithic Spring Boot project for scenic ticket reservation and verification.

Current repository status: **Phase 2 - core business loop**.

Implemented in this phase:

- User login (database based)
- JWT authentication (without Spring Security)
- Scenic list query
- Ticket list and detail query
- Basic order creation
- My order list and detail query
- Mock payment
- Basic ticket verification

Not implemented in this phase:

- Redis pre-deduction
- Kafka async ordering
- Redisson lock
- Caffeine/Canal/Quartz advanced capabilities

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

