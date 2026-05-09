-- 限时特惠课程下单脚本（课程版）
-- ARGV[1] courseId
-- ARGV[2] userId
-- ARGV[3] orderId
local courseId = ARGV[1]
local userId = ARGV[2]
local orderId = ARGV[3]

-- 库存 key 由 CourseServiceImpl.addFlashCourse 预热写入
local stockKey = 'flash:course:stock:' .. courseId
-- 一人一单校验集合
local orderKey = 'flash:course:order:' .. courseId

local stock = tonumber(redis.call('get', stockKey) or '0')
if (stock <= 0) then
    return 1
end

if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end

redis.call('incrby', stockKey, -1)
redis.call('sadd', orderKey, userId)

-- 发送消息到 Stream 队列，供消费者异步落库
redis.call('xadd', 'flash:course:orders', '*',
    'userId', userId,
    'courseId', courseId,
    'id', orderId,
    'orderType', '2'
)
return 0
