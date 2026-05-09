-- Sliding window rate limiter (atomic)
-- KEYS[1] = zset key
-- ARGV[1] = nowMs
-- ARGV[2] = windowMs
-- ARGV[3] = limit
-- ARGV[4] = member (unique)

local key = KEYS[1]
local now = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local limit = tonumber(ARGV[3])
local member = ARGV[4]

-- remove outside window
redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
-- add this request
redis.call('ZADD', key, now, member)
local count = redis.call('ZCARD', key)
-- expire slightly longer than window
redis.call('PEXPIRE', key, window + 1000)

if count > limit then
  -- rollback this request so it doesn't pollute window
  redis.call('ZREM', key, member)
  return 0
end
return 1

