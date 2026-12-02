package com.upc.cuentix.controllers;

import com.upc.cuentix.services.ClientOverviewService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
public class ClientOverviewController {
  private final ClientOverviewService overview;

  @GetMapping("/api/cliente/resumen")
  public ClientOverviewService.Overview load(HttpSession session) {
    return overview.load((Integer) session.getAttribute("usuarioId"));
  }

  @GetMapping("/api/cliente/resumen/pagos")
  public ClientOverviewService.PaymentPage history(
      HttpSession session, @RequestParam(defaultValue = "0") int pagina) {
    if (pagina < 0 || pagina > Integer.MAX_VALUE / ClientOverviewService.PAYMENT_PAGE_SIZE) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida");
    }
    return overview.history((Integer) session.getAttribute("usuarioId"), pagina);
  }
}
