package gr.dit.hua.courier.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configures authentication and request access rules for the Courier API.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Creates the security configuration.
     */
    public SecurityConfig() {
    }

    /**
     * Defines the application's security filter chain.
     *
     * @param http Spring Security HTTP configuration
     * @return configured security filter chain
     * @throws Exception if the security configuration cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Allow Spring Boot to render handled error responses.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Keep health checks and Swagger documentation accessible.
                        .requestMatchers(
                                "/actuator/health",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Require authentication for all delivery operations.
                        .requestMatchers("/api/v1/deliveries/**").authenticated()

                        // Reject requests to paths not explicitly allowed above.
                        .anyRequest().denyAll()
                )
                // The API is stateless; requests do not use session-based CSRF tokens.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}