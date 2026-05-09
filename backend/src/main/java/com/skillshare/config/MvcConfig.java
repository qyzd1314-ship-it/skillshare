package com.skillshare.config;

import com.skillshare.interceptor.RateLimitInterceptor;
import com.skillshare.utils.LoginInterceptor;
import com.skillshare.utils.RefreshTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;

@Configuration
public class MvcConfig implements WebMvcConfigurer {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 登录拦截器
        registry.addInterceptor(new LoginInterceptor()).excludePathPatterns(
                "/user/code",
                "/user/login",
                // API 文档/Swagger/Knife4j（避免访问 /doc.html 被拦截返回 401）
                "/doc.html",
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/swagger-resources/**",
                "/webjars/**",
                "/v2/api-docs",
                "/v3/api-docs/**",
                "/showcase/hot",
                "/talent/**",
                "/skill-category/**",
                "/upload/**",
                "/course/**",
                "/time-slot/available",
                "/course-review/of/course/**"
        ).order(1);

        // Token刷新拦截器
        registry.addInterceptor(new RefreshTokenInterceptor(stringRedisTemplate)).order(0);

        // 限流拦截器
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns(
                        "/course-order/**",
                        "/lesson-booking/**",
                        "/wallet/**"
                ).order(2);
    }
}
