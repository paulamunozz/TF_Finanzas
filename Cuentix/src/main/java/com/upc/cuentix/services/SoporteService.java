package com.upc.cuentix.services;

import com.upc.cuentix.config.ResourceAccess;
import com.upc.cuentix.entities.SolicitudSoporte;
import com.upc.cuentix.repositories.SolicitudSoporteRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SoporteService {
  private final SolicitudSoporteRepository solicitudes;
  private final ResourceAccess access;

  public Integer registrar(Integer usuarioId, String correo, String asunto, String mensaje) {
    return solicitudes.save(new SolicitudSoporte(usuarioId, correo, asunto.strip(), mensaje.strip()))
        .getId();
  }

  public Bandeja listar(int pagina) {
    access.requireAdmin();
    var solicitudesPagina = solicitudes.findAll(PageRequest.of(pagina, 20, Sort.by("id").descending()));
    List<Solicitud> items = solicitudesPagina.getContent().stream()
        .map(s -> new Solicitud(s.getId(), s.getCorreo(), s.getAsunto(), s.getMensaje(), s.getCreadaEn()))
        .toList();
    return new Bandeja(items, solicitudesPagina.hasNext());
  }

  public record Solicitud(Integer id, String correo, String asunto, String mensaje, Instant creadaEn) {}

  public record Bandeja(List<Solicitud> items, boolean siguiente) {}
}
