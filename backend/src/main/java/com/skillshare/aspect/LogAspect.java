package com.skillshare.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;

/**
 * 接口日志切面
 * 记录所有Controller接口的请求和响应信息
 */
@Slf4j
@Aspect
@Component
public class LogAspect {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 定义切点 - 所有Controller层的方法
     */
    @Pointcut("execution(* com.skillshare.controller.*.*(..))")
    public void controllerPointcut() {
    }

    /**
     * 环绕通知
     */
    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        String requestURI = request.getRequestURI();
        String httpMethod = request.getMethod();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        // 记录请求日志
        long startTime = System.currentTimeMillis();
        log.info("[请求] {} {} - {}.{} - 参数: {}",
                httpMethod,
                requestURI,
                className,
                methodName,
                Arrays.toString(args));

        try {
            // 执行目标方法
            Object result = joinPoint.proceed();

            // 记录响应日志
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            String resultStr;
            try {
                resultStr = objectMapper.writeValueAsString(result);
                // 限制日志长度
                if (resultStr.length() > 500) {
                    resultStr = resultStr.substring(0, 500) + "...";
                }
            } catch (Exception e) {
                resultStr = result.toString();
            }

            log.info("[响应] {} {} - {}.{} - 耗时: {}ms - 结果: {}",
                    httpMethod,
                    requestURI,
                    className,
                    methodName,
                    duration,
                    resultStr);

            return result;
        } catch (Throwable throwable) {
            // 记录异常日志
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.error("[异常] {} {} - {}.{} - 耗时: {}ms - 错误: {}",
                    httpMethod,
                    requestURI,
                    className,
                    methodName,
                    duration,
                    throwable.getMessage());
            throw throwable;
        }
    }
}
