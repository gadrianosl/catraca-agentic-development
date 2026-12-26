package br.com.catraca.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrganizerSecurityProbeController {
  @GetMapping("/api/organizer/probe")
  String probe() {
    return "organizer-ok";
  }
}
