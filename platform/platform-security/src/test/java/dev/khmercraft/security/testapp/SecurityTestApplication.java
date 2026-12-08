package dev.khmercraft.security.testapp;

import dev.khmercraft.security.CurrentUser;
import dev.khmercraft.security.CurrentUsers;
import dev.khmercraft.security.RequireRole;
import java.util.Map;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Minimal servlet application that consumes platform-security exactly as a service would. */
@SpringBootApplication
public class SecurityTestApplication {

    @RestController
    static class ProbeController {

        @GetMapping({"/api/probe/public", "/api/v1/probe/public"})
        Map<String, Object> publicRoute() {
            return Map.of("anonymous", CurrentUsers.current().isEmpty());
        }

        @GetMapping({"/api/probe/me", "/api/v1/probe/me"})
        Map<String, Object> me(CurrentUser user) {
            return Map.of("id", user.id().toString(), "role", user.role(), "tokenVersion", user.tokenVersion());
        }

        @RequireRole("SELLER")
        @GetMapping({"/api/probe/seller", "/api/v1/probe/seller"})
        Map<String, Object> sellerOnly() {
            return Map.of("ok", true);
        }

        @RequireRole({"SELLER", "ADMIN"})
        @GetMapping("/api/probe/seller-or-admin")
        Map<String, Object> sellerOrAdmin() {
            return Map.of("ok", true);
        }
    }

    @RestController
    @RequireRole("ADMIN")
    static class AdminProbeController {

        @GetMapping("/api/probe/admin")
        Map<String, Object> adminOnly() {
            return Map.of("ok", true);
        }

        @RequireRole("BUYER")
        @GetMapping("/api/probe/admin/buyer-override")
        Map<String, Object> methodOverridesType() {
            return Map.of("ok", true);
        }
    }
}
