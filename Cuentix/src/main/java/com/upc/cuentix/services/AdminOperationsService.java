package com.upc.cuentix.services;

import com.upc.cuentix.config.ResourceAccess;
import com.upc.cuentix.repositories.AdminOperationsRepository;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminOperationsService {
  private final ResourceAccess access;
  private final AdminOperationsRepository data;

  public AdminOperationsRepository.Overview overview() {
    access.requireAdmin();
    return data.overview(LocalDate.now(CutoffService.LIMA));
  }

  public AdminOperationsRepository.Page<AdminOperationsRepository.User> users(
      String search, int role, String status, boolean newest, int page) {
    access.requireAdmin();
    if (role < 0 || role > 3) throw new IllegalArgumentException("Rol inválido");
    validate(status, Set.of("todos", "activo", "inactivo"), page);
    return data.users(search(search), role, status, newest, page);
  }

  public AdminOperationsRepository.Page<AdminOperationsRepository.Term> terms(
      String search, String status, boolean newest, int page) {
    access.requireAdmin();
    validate(status, Set.of("todas", "pendiente", "vencida", "pagada"), page);
    return data.terms(search(search), status, newest, page, LocalDate.now(CutoffService.LIMA));
  }

  private static void validate(String status, Set<String> allowed, int page) {
    if (!allowed.contains(status) || page < 0 || page > 1000000) {
      throw new IllegalArgumentException("Filtro o página inválidos");
    }
  }

  private static String search(String value) {
    if (value.length() > 120) throw new IllegalArgumentException("La búsqueda admite hasta 120 caracteres");
    return value.strip().toLowerCase(Locale.ROOT);
  }
}
