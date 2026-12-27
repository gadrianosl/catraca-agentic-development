package br.com.catraca.config;

import br.com.catraca.security.DatabaseUserDetailsService;
import br.com.catraca.security.PartnerApiKeyFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfiguration {
  @Bean
  PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

  @Bean
  DaoAuthenticationProvider authenticationProvider(DatabaseUserDetailsService users, PasswordEncoder encoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
    provider.setUserDetailsService(users);
    provider.setPasswordEncoder(encoder);
    return provider;
  }

  @Bean
  AuthenticationManager authenticationManager(DaoAuthenticationProvider provider) {
    return new ProviderManager(provider);
  }

  @Bean
  SecurityContextRepository securityContextRepository() { return new HttpSessionSecurityContextRepository(); }

  @Bean
  CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration cors = new CorsConfiguration();
    cors.setAllowedOrigins(List.of("http://localhost:4200"));
    cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    cors.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "X-Api-Key"));
    cors.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", cors);
    return source;
  }

  @Bean
  FilterRegistrationBean<PartnerApiKeyFilter> disableContainerRegistration(PartnerApiKeyFilter filter) {
    FilterRegistrationBean<PartnerApiKeyFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http, DaoAuthenticationProvider provider,
      SecurityContextRepository contextRepository, PartnerApiKeyFilter partnerApiKeyFilter) throws Exception {
    http.cors(Customizer.withDefaults())
      .authenticationProvider(provider)
      .addFilterBefore(partnerApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
      .securityContext(context -> context.securityContextRepository(contextRepository))
      .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
      .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        .ignoringRequestMatchers("/api/partner/**"))
      .authorizeHttpRequests(auth -> auth
        .requestMatchers("/actuator/health", "/api/auth/csrf", "/api/auth/register", "/api/auth/login").permitAll()
        .requestMatchers("/api/auth/me").authenticated()
        .requestMatchers("/api/organizer/**").hasRole("ORGANIZER")
        .requestMatchers("/api/participant/**").hasRole("PARTICIPANT")
        .anyRequest().permitAll())
      .exceptionHandling(errors -> errors
        .authenticationEntryPoint((request, response, exception) -> {
          response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
          response.setContentType(MediaType.APPLICATION_JSON_VALUE);
          response.getWriter().write("{\"error\":\"unauthorized\"}");
        })
        .accessDeniedHandler((request, response, exception) -> {
          response.setStatus(HttpServletResponse.SC_FORBIDDEN);
          response.setContentType(MediaType.APPLICATION_JSON_VALUE);
          response.getWriter().write("{\"error\":\"forbidden\"}");
        }))
      .formLogin(form -> form.disable())
      .httpBasic(basic -> basic.disable())
      .logout(logout -> logout.logoutUrl("/api/auth/logout")
        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(HttpServletResponse.SC_NO_CONTENT))
        .invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID"));
    return http.build();
  }
}
