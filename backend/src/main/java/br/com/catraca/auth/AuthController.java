package br.com.catraca.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService authService;
  private final AuthenticationManager authenticationManager;
  private final SecurityContextRepository contextRepository;

  public AuthController(AuthService authService, AuthenticationManager authenticationManager,
      SecurityContextRepository contextRepository) {
    this.authService = authService;
    this.authenticationManager = authenticationManager;
    this.contextRepository = contextRepository;
  }

  @GetMapping("/csrf")
  public Map<String, String> csrf(CsrfToken token) {
    return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
  }

  @PostMapping("/register")
  public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
    authService.registerParticipant(request.name(), request.email(), request.password());
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "participant_created"));
  }

  @PostMapping("/login")
  public Map<String, Object> login(@Valid @RequestBody LoginRequest request,
      HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
    Authentication authentication = authenticationManager.authenticate(
      UsernamePasswordAuthenticationToken.unauthenticated(request.email().toLowerCase(), request.password()));
    // Rotate an existing pre-authentication session to mitigate session fixation.
    if (servletRequest.getSession(false) != null) servletRequest.changeSessionId();
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    contextRepository.saveContext(context, servletRequest, servletResponse);
    return Map.of("email", authentication.getName(),
      "role", authentication.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
  }

  @GetMapping("/me")
  public Map<String, Object> me(Authentication authentication) {
    return Map.of("email", authentication.getName(),
      "role", authentication.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
  }

  public record RegisterRequest(@NotBlank @Size(max = 120) String name,
      @NotBlank @Email @Size(max = 190) String email,
      @NotBlank @Size(min = 12, max = 72) String password) {}
  public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
}