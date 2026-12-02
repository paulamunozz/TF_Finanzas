package com.upc.cuentix.controllers;

import com.upc.cuentix.services.SoporteService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class SoporteController {
  private final SoporteService soporte;

  @PostMapping("/api/support")
  @ResponseStatus(HttpStatus.CREATED)
  public Confirmacion registrar(@Valid @RequestBody Peticion peticion, HttpSession session) {
    Integer usuarioId = (Integer) session.getAttribute("usuarioId");
    return new Confirmacion(
        soporte.registrar(usuarioId, peticion.correo(), peticion.asunto(), peticion.mensaje()));
  }

  @GetMapping("/api/admin/support")
  public SoporteService.Bandeja listar(@RequestParam(defaultValue = "0") int pagina) {
    return soporte.listar(pagina);
  }

  public record Confirmacion(Integer id) {}

  public record Peticion(
      @NotBlank(message = "Indica un correo de contacto")
          @Email(message = "Indica un correo válido")
          @Size(max = 254, message = "El correo admite hasta 254 caracteres") String correo,
      @NotBlank(message = "Indica el asunto")
          @Size(max = 120, message = "El asunto admite hasta 120 caracteres") String asunto,
      @NotBlank(message = "Describe el problema")
          @Size(max = 2000, message = "El mensaje admite hasta 2000 caracteres") String mensaje) {}
}
