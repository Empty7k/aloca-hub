package io.github.empty7k.alocahub.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.github.empty7k.alocahub.security.CorrelationIdFilter;
import io.github.empty7k.alocahub.security.InMemoryRateLimitStore;
import io.github.empty7k.alocahub.security.JwtTokenService;
import io.github.empty7k.alocahub.security.RateLimitFilter;
import io.github.empty7k.alocahub.security.RestAccessDeniedHandler;
import io.github.empty7k.alocahub.security.RestAuthenticationEntryPoint;
import io.github.empty7k.alocahub.service.AuditoriaService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.HeaderWriterFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    @Value("${security.jwt.issuer:aloca-hub}")
    private String jwtIssuer;

    @Value("${security.jwt.expiration-seconds:3600}")
    private long jwtExpirationSeconds;

    @Value("${security.cors.allowed-origins:http://localhost:3000,http://localhost:5173}")
    private String allowedOrigins;

    @Value("${security.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${security.rate-limit.login-requests-per-minute:15}")
    private int loginRequestsPerMinute;

    @Value("${security.rate-limit.api-requests-per-minute:120}")
    private int apiRequestsPerMinute;

    @Value("${security.rate-limit.ai-requests-per-minute:20}")
    private int aiRequestsPerMinute;

    @Value("${security.rate-limit.trust-proxy-headers:false}")
    private boolean trustProxyHeaders;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecretKey jwtSecretKey() {
        byte[] bytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET deve possuir no mínimo 32 bytes.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtTokenService jwtTokenService(JwtEncoder jwtEncoder) {
        return new JwtTokenService(jwtEncoder, jwtIssuer, jwtExpirationSeconds);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::strip)
                .filter(origin -> !origin.isEmpty())
                .toList();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", CorrelationIdFilter.HEADER_NAME));
        configuration.setExposedHeaders(List.of("Location", CorrelationIdFilter.HEADER_NAME));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            JwtDecoder jwtDecoder,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            CorsConfigurationSource corsConfigurationSource,
            ObjectProvider<AuditoriaService> auditoriaServiceProvider) throws Exception {

        RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(objectMapper);
        RestAccessDeniedHandler accessDeniedHandler = new RestAccessDeniedHandler(
                objectMapper,
                auditoriaServiceProvider.getIfAvailable());
        CorrelationIdFilter correlationIdFilter = new CorrelationIdFilter();
        RateLimitFilter rateLimitFilter = new RateLimitFilter(
                rateLimitEnabled,
                loginRequestsPerMinute,
                apiRequestsPerMinute,
                aiRequestsPerMinute,
                trustProxyHeaders,
                new InMemoryRateLimitStore(),
                objectMapper);

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .contentTypeOptions(Customizer.withDefaults())
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .permissionsPolicyHeader(permissions -> permissions
                                .policy("geolocation=(), microphone=(), camera=()")))
                .addFilterBefore(correlationIdFilter, HeaderWriterFilter.class)
                .addFilterBefore(rateLimitFilter, BearerTokenAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/refresh", "/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .requestMatchers("/actuator/metrics", "/actuator/metrics/**").hasRole("ADMIN")
                        .requestMatchers("/auth/usuarios/**", "/auditoria/**").hasRole("ADMIN")
                        .requestMatchers("/auth/me", "/auth/me/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/ai/ask").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/ai/reindexar").hasAnyRole("ADMIN", "GESTOR")
                        .requestMatchers(HttpMethod.POST, "/api/ai/simular-alocacao").hasAnyRole("ADMIN", "GESTOR", "RECRUTADOR")
                        .requestMatchers(HttpMethod.GET,
                                "/cargos/**", "/cursos/**", "/instituicoes/**", "/linguagens/**", "/trilhas/**"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST,
                                "/cargos/**", "/cursos/**", "/instituicoes/**", "/linguagens/**", "/trilhas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR")
                        .requestMatchers(HttpMethod.PUT,
                                "/cargos/**", "/cursos/**", "/instituicoes/**", "/linguagens/**", "/trilhas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR")
                        .requestMatchers(HttpMethod.DELETE,
                                "/cargos/**", "/cursos/**", "/instituicoes/**", "/linguagens/**", "/trilhas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR")
                        .requestMatchers(HttpMethod.GET,
                                "/candidatos/**", "/candidaturas/**"
                        ).hasAnyRole("ADMIN", "GESTOR", "RECRUTADOR")
                        .requestMatchers(HttpMethod.GET,
                                "/empresas/**", "/colaboradores/**", "/alocacoes/**",
                                "/vagas/**", "/dashboard/**"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST,
                                "/empresas/**", "/candidatos/**", "/colaboradores/**", "/alocacoes/**",
                                "/vagas/**", "/candidaturas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR", "GESTOR")
                        .requestMatchers(HttpMethod.PUT,
                                "/empresas/**", "/candidatos/**", "/colaboradores/**", "/alocacoes/**",
                                "/vagas/**", "/candidaturas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR", "GESTOR")
                        .requestMatchers(HttpMethod.PATCH,
                                "/empresas/**", "/candidatos/**", "/colaboradores/**", "/alocacoes/**",
                                "/vagas/**", "/candidaturas/**"
                        ).hasAnyRole("ADMIN", "RECRUTADOR", "GESTOR")
                        .requestMatchers(HttpMethod.DELETE,
                                "/empresas/**", "/candidatos/**", "/colaboradores/**", "/alocacoes/**",
                                "/vagas/**", "/candidaturas/**"
                        ).hasAnyRole("ADMIN", "GESTOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }
}
