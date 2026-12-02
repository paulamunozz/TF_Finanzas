package com.upc.cuentix.entities;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "solicitud_soporte")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SolicitudSoporte {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "usuario_id", nullable = false)
  private Integer usuarioId;

  @Column(nullable = false, length = 254)
  private String correo;

  @Column(nullable = false, length = 120)
  private String asunto;

  @Column(nullable = false, length = 2000)
  private String mensaje;

  @Column(name = "creada_en", nullable = false)
  private Instant creadaEn;

  public SolicitudSoporte(Integer usuarioId, String correo, String asunto, String mensaje) {
    this.usuarioId = usuarioId;
    this.correo = correo;
    this.asunto = asunto;
    this.mensaje = mensaje;
    this.creadaEn = Instant.now();
  }
}
