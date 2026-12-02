package com.upc.cuentix.controllers;

import com.upc.cuentix.repositories.AdminOperationsRepository;
import com.upc.cuentix.services.AdminOperationsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/operaciones")
@RequiredArgsConstructor
public class AdminOperationsController {
  private final AdminOperationsService service;

  @GetMapping
  public AdminOperationsRepository.Overview overview() {
    return service.overview();
  }

  @GetMapping("/usuarios")
  public AdminOperationsRepository.Page<AdminOperationsRepository.User> users(
      @RequestParam(defaultValue = "") String buscar, @RequestParam(defaultValue = "0") int rol,
      @RequestParam(defaultValue = "todos") String estado, @RequestParam(defaultValue = "false") boolean recientes,
      @RequestParam(defaultValue = "0") int pagina) {
    return service.users(buscar, rol, estado, recientes, pagina);
  }

  @GetMapping("/cuotas")
  public AdminOperationsRepository.Page<AdminOperationsRepository.Term> terms(
      @RequestParam(defaultValue = "") String buscar, @RequestParam(defaultValue = "todas") String estado,
      @RequestParam(defaultValue = "false") boolean recientes, @RequestParam(defaultValue = "0") int pagina) {
    return service.terms(buscar, estado, recientes, pagina);
  }
}
