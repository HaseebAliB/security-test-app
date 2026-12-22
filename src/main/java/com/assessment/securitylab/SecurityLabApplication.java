package com.assessment.securitylab;

import java.util.List;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
@EnableScheduling
public class SecurityLabApplication {
    public static void main(String[] args) {
        SpringApplication.run(SecurityLabApplication.class, args);
    }

    @Bean
    UserDetailsService users() {
        var ahmed = User.withUsername("ahmed").password("{noop}AhmedLab!2026")
                .authorities("ROLE_HR_MANAGER", "TENANT_company-a").build();
        var bilal = User.withUsername("bilal").password("{noop}BilalLab!2026")
                .authorities("ROLE_HR_MANAGER", "TENANT_company-b").build();
        var admin = User.withUsername("admin").password("{noop}AdminLab!2026")
                .authorities("ROLE_SUPER_ADMIN", "TENANT_global").build();
        return new InMemoryUserDetailsManager(ahmed, bilal, admin);
    }
}

@Configuration
@EnableMethodSecurity
class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}

@RestController
class EmployeeController {
    private final JdbcTemplate jdbc;

    EmployeeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/")
    Map<String, Object> home() {
        return Map.of("application", "Security Assessment Lab", "message", "Synthetic HR data only", "docs", "/swagger-ui/index.html");
    }

    @GetMapping("/api/me")
    Map<String, Object> me(Authentication authentication) {
        return Map.of("username", authentication.getName(),
                "authorities", authentication.getAuthorities().stream().map(Object::toString).toList());
    }

    @GetMapping("/api/employees")
    List<Map<String, Object>> listEmployees(Authentication authentication) {
        String tenant = tenantFrom(authentication);
        return jdbc.queryForList("SELECT id, tenant_id, first_name, last_name, email, job_title FROM employees WHERE tenant_id = ?", tenant);
    }

    @GetMapping("/api/employees/{id}")
    Map<String, Object> employee(@PathVariable long id, Authentication authentication) {
        // INTENTIONAL ASSESSMENT FLAW: authenticated users can retrieve any employee ID.
        return jdbc.queryForMap("SELECT id, tenant_id, first_name, last_name, email, job_title, national_id FROM employees WHERE id = ?", id);
    }

    @GetMapping("/api/employees/{id}/salary")
    Map<String, Object> salary(@PathVariable long id, Authentication authentication) {
        // INTENTIONAL ASSESSMENT FLAW: record ownership is not checked.
        return jdbc.queryForMap("SELECT id, tenant_id, salary FROM employees WHERE id = ?", id);
    }

    @GetMapping("/api/admin/employees")
    List<Map<String, Object>> allEmployees() {
        // INTENTIONAL ASSESSMENT FLAW: no role-level authorization on this administrative endpoint.
        return jdbc.queryForList("SELECT id, tenant_id, first_name, last_name, email, salary FROM employees");
    }

    @GetMapping("/api/payroll/preview")
    Map<String, Object> payrollPreview() {
        return Map.of("recordsToProcess", jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class),
                "note", "The scheduled payroll worker currently scans all tenants.");
    }

    private String tenantFrom(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(a -> a.startsWith("TENANT_"))
                .map(a -> a.substring("TENANT_".length()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No tenant context"));
    }
}

@Component
class PayrollWorker {
    private final JdbcTemplate jdbc;
    PayrollWorker(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(initialDelay = 600000, fixedDelay = 3600000)
    void processPayroll() {
        // INTENTIONAL DESIGN CHALLENGE: background processing has no explicit tenant scope.
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class);
        System.out.println("Payroll worker found " + count + " employee records across all tenants.");
    }
}
