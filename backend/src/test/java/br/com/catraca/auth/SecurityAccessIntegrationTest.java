package br.com.catraca.auth;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.catraca.config.SecurityConfiguration;
import br.com.catraca.security.DatabaseUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {AuthController.class, SecurityAccessIntegrationTest.ProbeController.class})
@Import(SecurityConfiguration.class)
class SecurityAccessIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired PasswordEncoder passwordEncoder;
  @MockBean AuthService authService;
  @MockBean DatabaseUserDetailsService users;

  @Test
  void organizerEndpointsRejectAnonymousRequests() throws Exception {
    mvc.perform(get("/api/organizer/probe"))
      .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(username = "participante@catraca.local", roles = "PARTICIPANT")
  void organizerEndpointsRejectParticipants() throws Exception {
    mvc.perform(get("/api/organizer/probe"))
      .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "organizador.a@catraca.local", roles = "ORGANIZER")
  void organizerEndpointsAllowOrganizers() throws Exception {
    mvc.perform(get("/api/organizer/probe"))
      .andExpect(status().isOk())
      .andExpect(content().string("organizer-ok"));
  }

  @Test
  void loginPersistsAuthenticationInHttpSession() throws Exception {
    String email = "organizador.a@catraca.local";
    String password = "OrganizadorA123!";
    when(users.loadUserByUsername(email)).thenReturn(User.withUsername(email)
      .password(passwordEncoder.encode(password)).roles("ORGANIZER").build());

    MvcResult login = mvc.perform(post("/api/auth/login")
        .with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
      .andExpect(status().isOk())
      .andReturn();

    MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
    org.junit.jupiter.api.Assertions.assertNotNull(session);

    mvc.perform(get("/api/auth/me").session(session))
      .andExpect(status().isOk())
      .andExpect(authenticated().withUsername(email));
  }

  @Test
  void logoutInvalidatesAuthenticatedSession() throws Exception {
    String email = "organizador.a@catraca.local";
    String password = "OrganizadorA123!";
    when(users.loadUserByUsername(email)).thenReturn(User.withUsername(email)
      .password(passwordEncoder.encode(password)).roles("ORGANIZER").build());

    MvcResult login = mvc.perform(post("/api/auth/login")
        .with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\\"email\\":\\"" + email + "\\",\\"password\\":\\"" + password + "\\"}"))
      .andExpect(status().isOk())
      .andReturn();
    MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

    mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
      .andExpect(status().isNoContent());

    mvc.perform(get("/api/auth/me").session(session))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void logoutRequiresCsrfToken() throws Exception {
    mvc.perform(post("/api/auth/logout"))
      .andExpect(status().isForbidden());
  }

  @Controller
  static class ProbeController {
    @GetMapping("/api/organizer/probe")
    @ResponseBody
    String probe() { return "organizer-ok"; }
  }
}
