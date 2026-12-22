package com.assessment.securitylab;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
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
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(PasswordEncoder encoder) {
        var ahmed = User.withUsername("ahmed").password(encoder.encode("AhmedLab!2026"))
                .authorities("ROLE_HR_MANAGER", "TENANT_company-a").build();
        var bilal = User.withUsername("bilal").password(encoder.encode("BilalLab!2026"))
                .authorities("ROLE_HR_MANAGER", "TENANT_company-b").build();
        var admin = User.withUsername("admin").password(encoder.encode("AdminLab!2026"))
                .authorities("ROLE_SUPER_ADMIN", "TENANT_global").build();
        return new InMemoryUserDetailsManager(ahmed, bilal, admin);
    }

    @Bean
    SecretKey jwtSecretKey() {
        // Fixed demo-only key. Never use this key or pattern for production secrets.
        return new SecretKeySpec("assessment-demo-signing-key-change-before-real-use-2026".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("authorities");
        authorities.setAuthorityPrefix("");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}

@Configuration
@EnableMethodSecurity
class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/api/auth/login", "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}

@RestController
class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder encoder;

    AuthController(AuthenticationManager authenticationManager, JwtEncoder encoder) {
        this.authenticationManager = authenticationManager;
        this.encoder = encoder;
    }

    record LoginRequest(String username, String password) {}

    @PostMapping("/api/auth/login")
    Map<String, Object> login(@RequestBody LoginRequest request) {
        Authentication authenticated = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        Instant now = Instant.now();
        List<String> authorities = authenticated.getAuthorities().stream()
                .map(a -> a.getAuthority()).toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("security-assessment-lab")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .subject(authenticated.getName())
                .claim("authorities", authorities)
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return Map.of("token", token, "tokenType", "Bearer", "expiresIn", 1800);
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
