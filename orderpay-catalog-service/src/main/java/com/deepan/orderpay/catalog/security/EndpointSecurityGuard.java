
package com.deepan.orderpay.catalog.security;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Map;

@Component
public class EndpointSecurityGuard
        implements SmartInitializingSingleton {

    private static final String CONTROLLER_PACKAGE =
            "com.deepan.orderpay.catalog.controller";

    private final RequestMappingHandlerMapping handlerMapping;

    public EndpointSecurityGuard(
            @Qualifier("requestMappingHandlerMapping")
            RequestMappingHandlerMapping handlerMapping) {

        this.handlerMapping = handlerMapping;
    }

    @Override
    public void afterSingletonsInstantiated() {

        List<String> unprotected = findUnprotected(
                handlerMapping.getHandlerMethods(),
                CONTROLLER_PACKAGE
        );

        if (!unprotected.isEmpty()) {
            throw new IllegalStateException(
                    "Endpoints without an explicit access rule "
                            + "(add @AdminOnly, @AnyUser or @PreAuthorize): "
                            + unprotected
            );
        }
    }

    static List<String> findUnprotected(
            Map<RequestMappingInfo, HandlerMethod> handlers,
            String packagePrefix) {

        return handlers.entrySet().stream()

                .filter(entry ->
                        entry.getValue()
                                .getBeanType()
                                .getName()
                                .startsWith(packagePrefix))

                .filter(entry ->
                        !isProtected(entry.getValue()))

                .map(entry ->
                        entry.getValue()
                                .getMethod()
                                .getDeclaringClass()
                                .getSimpleName()
                                + "."
                                + entry.getValue().getMethod().getName()
                                + " "
                                + entry.getKey())

                .sorted()
                .toList();
    }

    static boolean isProtected(HandlerMethod handler) {

        return AnnotatedElementUtils.hasAnnotation(
                handler.getMethod(),
                PreAuthorize.class
        )
                ||
                AnnotatedElementUtils.hasAnnotation(
                        ClassUtils.getUserClass(
                                handler.getBeanType()
                        ),
                        PreAuthorize.class
                );
    }
}
