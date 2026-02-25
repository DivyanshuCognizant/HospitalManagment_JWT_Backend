package com.example.HealthCareManagement.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class LoggingAspect {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    // Pointcut for all methods in Service and Controller packages
    @Pointcut("execution(* com.example.HealthCareManagement.service.*.*(..)) || " +
            "execution(* com.example.HealthCareManagement.controller.*.*(..))")
    public void applicationPackagePointcut() {}

    // Logs before every method call
    @Before("applicationPackagePointcut()")
    public void logBefore(JoinPoint joinPoint) {
        logger.info("==> Method Started: {}.{}() with arguments = {}",
                joinPoint.getSignature().getDeclaringTypeName(),
                joinPoint.getSignature().getName(),
                Arrays.toString(joinPoint.getArgs()));
    }

    // THE CRITICAL PART: Logs exactly what went wrong
    @AfterThrowing(pointcut = "applicationPackagePointcut()", throwing = "e")
    public void logAfterThrowing(JoinPoint joinPoint, Throwable e) {
        logger.error("!!! ERROR in {}.{}()",
                joinPoint.getSignature().getDeclaringTypeName(),
                joinPoint.getSignature().getName());
        logger.error("!!! CAUSE: {}", e.getMessage() != null ? e.getMessage() : e.toString());

        // This prints the stack trace so you can see the line number in the console
        e.printStackTrace();
    }
}