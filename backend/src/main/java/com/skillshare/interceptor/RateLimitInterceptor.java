package com.skillshare.interceptor;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.skillshare.dto.Result;
import com.skillshare.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

import static com.skillshare.utils.RedisConstants.LOGIN_USER_KEY;

/**
 * 接口限流拦截器
 * 基于Redis实现滑动窗口限流
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    // 限流配置
    private static final int DEFAULT_LIMIT = 100; // 默认每分钟100次
    private static final int FLASH_COURSE_LIMIT = 10; // 秒杀接口每分钟10次
    private static final Duration WINDOW_SIZE = Duration.ofMinutes(1);

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT;
    static {
        RATE_LIMIT_SCRIPT = new DefaultRedisScript<>();
        RATE_LIMIT_SCRIPT.setLocation(new ClassPathResource("rate_limit.lua"));
        RATE_LIMIT_SCRIPT.setResultType(Long.class);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 获取用户ID
        Long userId = UserHolder.getUser() != null ? UserHolder.getUser().getId() : null;
        if (userId == null) {
            return true; // 未登录用户不限制
        }

        // 获取请求路径
        String uri = request.getRequestURI();

        // 根据接口类型设置不同的限流阈值
        int limit = getLimit(uri);

        // 归一化 bucket，避免把完整 uri（含 path 变量）塞入 key 导致 key 爆炸
        String bucket = normalizeBucket(uri);
        String rateLimitKey = "rate:limit:" + userId + ":" + bucket;

        long nowMs = System.currentTimeMillis();
        long windowMs = WINDOW_SIZE.toMillis();
        // 保证 member 唯一：同一毫秒内多请求也不冲突
        String member = nowMs + "-" + UUID.randomUUID().toString().substring(0, 8);

        Long allowed = stringRedisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                Collections.singletonList(rateLimitKey),
                String.valueOf(nowMs),
                String.valueOf(windowMs),
                String.valueOf(limit),
                member
        );

        if (allowed == null || allowed == 0L) {
            log.warn("用户 {} 访问 {} 触发限流(bucket={})", userId, uri, bucket);
            response.setContentType("application/json;charset=UTF-8");
            response.setStatus(429);
            response.getWriter().write(JSONUtil.toJsonStr(Result.fail("请求过于频繁，请稍后再试")));
            return false;
        }
        return true;
    }

    /**
     * 根据接口路径获取限流阈值
     */
    private int getLimit(String uri) {
        if (uri.contains("/course-order/flash")) {
            return FLASH_COURSE_LIMIT;
        }
        return DEFAULT_LIMIT;
    }

    /**
     * 将 uri 映射到有限集合的 bucket，减少 Redis key 数量。
     */
    private String normalizeBucket(String uri) {
        if (StrUtil.isBlank(uri)) {
            return "unknown";
        }
        // 重点保护的接口单独 bucket
        if (uri.startsWith("/course-order/flash")) {
            return "course-order:flash";
        }
        if (uri.startsWith("/course-order/pay")) {
            return "course-order:pay";
        }
        if (uri.startsWith("/course-order/refund")) {
            return "course-order:refund";
        }
        if (uri.startsWith("/course-order/cancel")) {
            return "course-order:cancel";
        }
        if (uri.startsWith("/wallet")) {
            return "wallet";
        }
        if (uri.startsWith("/lesson-booking")) {
            return "lesson-booking";
        }
        // fallback：按一级 path
        int i = uri.indexOf('/', 1);
        if (i > 0) {
            return uri.substring(1, i);
        }
        return uri.replace("/", "");
    }
}
