package com.yuhhz52.user_service.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;
// LoggingAspect là một class ứng dụng kỹ thuật AOP tự động ghi lại nhật ký (log) hoạt động của ứng dụng mà không cần phải viết lặp đi lặp lại các dòng log.info(...) vào từng Controller hay Service.
@Aspect
@Component
@Slf4j
public class LoggingAspect {
    // Chặn tất cả các hàm nằm trong package controller và service
    @Pointcut("execution(* com.yuhhz52.user_service.service.UserService.*(..))")
    public void userServiceMethods() {}

    @Before("userServiceMethods()")
    public void logBeforeServiceMethods(JoinPoint joinPoint) {
        log.info("Calling UserService method: {} with arguments: {}",
                joinPoint.getSignature().getName(), joinPoint.getArgs());
    }
    @AfterReturning(pointcut = "userServiceMethods()", returning = "result")
    public void logAfterReturningServiceMethods(JoinPoint joinPoint, Object result) {
        log.info("UserService method: {} returned: {}", joinPoint.getSignature().getName(), result);
    }
}
