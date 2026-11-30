package com.iatechnology.platform.aspect;


import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private final com.iatechnology.platform.service.AuditLogService auditLogService;

    public LoggingAspect(com.iatechnology.platform.service.AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    private String getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !authentication.getName().equals("anonymousUser")) {
            return authentication.getName();
        }
        return "System/Anonymous";
    }

    @AfterReturning(pointcut = "execution(* com.iatechnology.platform.service.*.create*(..)) || execution(* com.iatechnology.platform.service.*.save*(..))", returning = "result")
    public void logCreation(JoinPoint joinPoint, Object result) {
        String entityName = target(joinPoint);
        String user = getCurrentUser();
        log.info("Action [CREATE] exécutée dans {} par User '{}' - Succès", entityName, user);
        auditLogService.logAction("CREATE", entityName, user);
    }

    @AfterReturning(pointcut = "execution(* com.iatechnology.platform.service.*.update*(..))", returning = "result")
    public void logUpdate(JoinPoint joinPoint, Object result) {
        String entityName = target(joinPoint);
        String user = getCurrentUser();
        log.info("Action [UPDATE] exécutée dans {} par User '{}' - Succès", entityName, user);
        auditLogService.logAction("UPDATE", entityName, user);
    }

    @AfterReturning("execution(* com.iatechnology.platform.service.*.delete*(..))")
    public void logDeletion(JoinPoint joinPoint) {
        String entityName = target(joinPoint);
        String user = getCurrentUser();
        log.info("Action [DELETE] exécutée dans {} par User '{}' - Succès", entityName, user);
        auditLogService.logAction("DELETE", entityName, user);
    }

    /** « Publication#12 » plutôt que « PublicationService » quand le premier argument est un identifiant. */
    private static String target(JoinPoint joinPoint) {
        String name = joinPoint.getSignature().getDeclaringType().getSimpleName().replaceFirst("Service$", "");
        Object[] args = joinPoint.getArgs();
        return args.length > 0 && args[0] instanceof Number id ? name + "#" + id : name;
    }
}
