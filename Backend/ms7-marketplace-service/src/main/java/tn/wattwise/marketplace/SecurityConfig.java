package tn.wattwise.marketplace;


import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration
public class SecurityConfig {
    private HttpSecurity base(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/docs", "/docs/**", "/docs-json", "/docs-json/**",
                "/swagger-ui/**", "/api/v1/hello", "/error",
                "/actuator/health", "/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll().anyRequest().authenticated());
    }
    @Bean @Profile("local")
    SecurityFilterChain localSecurity(HttpSecurity http) throws Exception {
        return base(http).httpBasic(Customizer.withDefaults()).build();
    }
    @Bean @Profile("local")
    UserDetailsService localUsers(@Value("${LOCAL_DEMO_PASSWORD:demo12345}") String password) {
        var encoder = new BCryptPasswordEncoder();
        return new InMemoryUserDetailsManager(
            User.withUsername("customer").password("{bcrypt}" + encoder.encode(password)).roles("USER").build(),
            User.withUsername("customer2").password("{bcrypt}" + encoder.encode(password)).roles("USER").build(),
            User.withUsername("professional").password("{bcrypt}" + encoder.encode(password)).roles("USER").build(),
            User.withUsername("admin").password("{bcrypt}" + encoder.encode(password)).roles("ADMIN").build());
    }
    @Bean @Profile("!local")
    SecurityFilterChain jwtSecurity(HttpSecurity http) throws Exception {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            var authorities = new ArrayList<org.springframework.security.core.GrantedAuthority>();
            Map<String,Object> realm = jwt.getClaimAsMap("realm_access");
            if (realm != null && realm.get("roles") instanceof Collection<?> roles && roles.contains("ADMIN"))
                authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            return authorities;
        });
        return base(http).oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter))).build();
    }
    @Bean OpenAPI api(Environment environment) {
        boolean local = environment.acceptsProfiles(Profiles.of("local"));
        return new OpenAPI().info(new Info().title("MS7 Energy Marketplace API").version("1.0"))
            .components(new Components().addSecuritySchemes("identity", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme(local ? "basic" : "bearer")))
            .addSecurityItem(new SecurityRequirement().addList("identity"));
    }
}
