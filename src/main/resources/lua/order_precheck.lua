-- KEYS[1]: ticket:stock:{ticketId}
-- KEYS[2]: ticket:order:user:{ticketId}
-- ARGV[1]: userId
-- ARGV[2]: quantity

local stockKey = KEYS[1]
local userOrderKey = KEYS[2]
local userId = tostring(ARGV[1])
local quantity = tonumber(ARGV[2])

local stock = redis.call('GET', stockKey)
if not stock then
    return -2
end

stock = tonumber(stock)
if stock < quantity then
    return 0
end

if redis.call('SISMEMBER', userOrderKey, userId) == 1 then
    return -1
end

redis.call('DECRBY', stockKey, quantity)
redis.call('SADD', userOrderKey, userId)
return 1

