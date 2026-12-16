package com.deepan.orderpay.gateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/internal")
public class UserContextController {

    @GetMapping("/user-context")
    public Map<String, String> getUserContext(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Roles") String roles) {

        return Map.of(
                "userId", userId,
                "email", email,
                "roles", roles
        );
    }
}
