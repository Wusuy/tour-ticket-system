# 核心业务链路说明（文字版流程图）

## 1. 登录链路

- **入口接口**
  - `POST /api/auth/login`

- **Controller**
  - `AuthController.login()` 接收 `LoginRequest`，做参数校验后调用 `AuthService.login()`，返回 `Result<LoginVO>`。

- **Service**
  - `AuthServiceImpl.login()`：
    1. 用 `UserMapper` 按 `username` 查用户。
    2. 校验密码。
    3. 校验用户状态是否可用（`status=1`）。
    4. 用 `JwtUtil.generateToken(userId)` 生成 token。
    5. 组装 `LoginVO` 返回。

- **Mapper / Redis / Kafka / Job**
  - Mapper：`UserMapper.selectOne(...)`
  - Redis/Kafka/Job：该链路不涉及。

- **关键判断**
  1. 用户是否存在。
  2. 密码是否匹配。
  3. 用户是否启用。

- **状态变化**
  - 无数据库状态变更；仅生成 JWT。

- **异常或补偿点**
  - 用户不存在或密码错误：`BizException(401, "Username or password is incorrect")`
  - 用户禁用：`BizException(403, "User is disabled")`
  - 统一由 `GlobalExceptionHandler` 转为 `Result.fail(...)`。

- **最终结果**
  - 成功：返回 token + 用户基础信息。
  - 失败：返回统一错误结果。

---

## 2. 下单链路（Redis + Lua + Kafka）

- **入口接口**
  - `POST /api/order/create`

- **Controller**
  - `OrderController.create()` 从 `UserContext` 取当前登录用户，调用 `OrderService.createOrder(userId, request)`。

- **Service**
  - `OrderServiceImpl.createOrder()`：
    1. 基础业务校验（`quantity > 0`、门票存在/可售、售卖时间、限购）。
    2. 生成 `requestId`、`orderNo`、`totalAmount`。
    3. 调 `StockService.preDeductStock()` 执行 Redis + Lua 原子预扣。
    4. 构造 `OrderCreateMessage`。
    5. 调 `OrderProducer.sendOrderCreateMessage()` 发 Kafka。
    6. 快速返回 `OrderVO(status=PROCESSING, message=Order accepted and processing)`。

- **Mapper / Redis / Kafka / Job**
  - Mapper：`TicketMapper.selectById`、`TicketOrderMapper.sumPurchasedQuantity`
  - Redis：`StockServiceImpl.preDeductStock()` 执行 `lua/order_precheck.lua`
  - Kafka：`KafkaOrderProducer` 发到 `order-create-topic`
  - Job：不涉及。

- **关键判断**
  1. 业务前置校验是否通过。
  2. Lua 返回码：成功/库存不足/重复下单/未预热。
  3. Kafka 发送是否成功（同步等待发送结果）。

- **状态变化**
  - Redis：预扣库存、写入用户下单标记集合。
  - DB：该阶段不落库（异步处理）。

- **异常或补偿点**
  - Lua 失败：直接抛业务异常（如 `Insufficient stock`）。
  - Kafka 发送失败：`rollbackPreDeduct(ticketId, userId, quantity, requestId)` 回滚 Redis 库存和用户标记。

- **最终结果**
  - 成功：接口快速返回 `PROCESSING`（表示已受理并入队）。
  - 失败：统一错误响应并做必要 Redis 回滚。

---

## 3. 异步建单链路

- **入口接口**
  - 逻辑入口是 Kafka 消息消费（非 HTTP）。
  - Topic：`order-create-topic`

- **Controller**
  - 无 Controller；由 `OrderCreateConsumer.consume(payload)` 触发。

- **Service**
  - `OrderAsyncServiceImpl.createOrderByMessage(message)`：
    1. 校验消息关键字段。
    2. 幂等检查：`orderNo` 是否已存在、`requestId` 是否已处理。
    3. DB 扣库存：`TicketMapper.deductStock(ticketId, quantity)`。
    4. 插入订单（`PENDING_PAYMENT`，含 `requestId`）。
    5. 删除相关缓存（`CacheService.invalidateTicketCache(...)`）。

- **Mapper / Redis / Kafka / Job**
  - Kafka：`OrderCreateConsumer` 监听 topic。
  - Mapper：`TicketOrderMapper.selectByOrderNo/selectByRequestId/insert`，`TicketMapper.deductStock`。
  - Redis：失败时走 `StockService.rollbackPreDeduct(..., requestId)`。
  - Job：不涉及。

- **关键判断**
  1. 是否重复消费（`orderNo/requestId`）。
  2. DB 库存扣减是否成功（受影响行数）。
  3. 订单 `insert` 是否成功。

- **状态变化**
  - DB：`ticket.available_stock` 减少、`ticket_order` 新增（`PENDING_PAYMENT`）。
  - Redis：正常成功不再改；失败时补偿恢复。
  - 缓存：删除 ticket 相关 key。

- **异常或补偿点**
  - DB 扣库存失败：回滚 Redis 预扣并记录日志。
  - `insert` 或其他异常：回滚 Redis 预扣并记录日志。
  - `DuplicateKeyException`：在消费者侧按幂等处理（不重复建单）。

- **最终结果**
  - 成功：订单最终落库，可通过 `GET /api/order/{orderNo}` 查询。
  - 失败：不落库，Redis 资格回滚，日志记录待追踪。

---

## 4. 超时关单与库存恢复链路

- **入口接口**
  - 自动：`OrderTimeoutCloseJob.run()` 定时触发。
  - 手动验收：`POST /api/order/close/timeout/run`。

- **Controller**
  - 手动触发走 `OrderController.runTimeoutCloseOnce()`，调用 `OrderLifecycleService.closeTimeoutOrders()`。

- **Service**
  - `OrderLifecycleServiceImpl.closeTimeoutOrders()`：
    1. 计算超时阈值（`now - order.timeout-minutes`）。
    2. 查询超时待支付订单。
    3. 逐单执行 `closeSingleTimeoutOrder()`：
       - 条件更新 `PENDING_PAYMENT -> CLOSED`（含 version）。
       - 恢复 DB 库存。
       - 调 `StockService.rollbackPreDeduct(..., requestId)` 恢复 Redis 库存并删除用户标记。
       - 删除 ticket 相关缓存。

- **Mapper / Redis / Kafka / Job**
  - Job：`OrderTimeoutCloseJob`（`@Scheduled`）
  - Mapper：`TicketOrderMapper.selectTimeoutPendingOrders/transitionToClosed`，`TicketMapper.restoreStock`
  - Redis：`StockService.rollbackPreDeduct`
  - Kafka：不涉及。

- **关键判断**
  1. 是否满足超时且仍是 `PENDING_PAYMENT`。
  2. 条件更新是否成功（防并发误关）。
  3. 回滚是否已做过（`requestId` 幂等标记）。

- **状态变化**
  - 订单：`PENDING_PAYMENT -> CLOSED`，写 `close_time`，`version + 1`。
  - 库存：DB + Redis 均回补。
  - 用户资格：从 `ticket:order:user:{ticketId}` set 移除 `userId`。
  - 缓存：ticket 相关 key 删除。

- **异常或补偿点**
  - 条件更新失败（已支付/已关闭等）：本次跳过，不重复处理。
  - Redis 补偿幂等：基于 `requestId` 标记避免重复恢复。

- **最终结果**
  - 超时未支付订单被安全关闭，库存和资格一致性恢复。

---

## 5. 核销链路

- **入口接口**
  - `POST /api/verify/check`

- **Controller**
  - `VerifyController.check()` 从 `UserContext` 取当前用户（作为 `verifierId`），调用 `VerifyService.check()`。

- **Service**
  - `VerifyServiceImpl.check()`：
    1. 按 `orderNo` 查订单。
    2. 严格校验必须 `PAID`。
    3. 条件更新 `PAID -> USED`（含 version）。
    4. 写入 `ticket_verify_record`。
    5. 返回核销结果。

- **Mapper / Redis / Kafka / Job**
  - Mapper：`TicketOrderMapper.selectByOrderNo/transitionToUsed`，`TicketVerifyRecordMapper.insert`
  - Redis/Kafka/Job：该链路不依赖。

- **关键判断**
  1. 订单是否存在。
  2. 状态是否 `PAID`。
  3. 条件更新是否成功（防并发重复核销）。
  4. 核销记录是否唯一（DB 唯一约束兜底）。

- **状态变化**
  - 订单：`PAID -> USED`，写 `verify_time`，`version + 1`。
  - 核销记录表：新增一条核销流水。

- **异常或补偿点**
  - `USED`：`Order already verified`
  - `CLOSED/CANCELED`：不可核销
  - 非 `PAID`：拒绝核销
  - 并发竞争导致条件更新失败：`Order status changed, verification rejected`
  - 核销记录唯一冲突：`Order already verified`

- **最终结果**
  - 只有一次核销能成功；重复/并发核销会被拦截并返回统一错误结果。

