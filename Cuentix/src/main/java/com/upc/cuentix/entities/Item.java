package com.upc.cuentix.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name ="item")
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item", nullable = false)
    private Integer id;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @ManyToOne
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne
    @JoinColumn(name = "compra_id")
    private Compra compra;

    @Column(name = "nombre_pactado")
    private String nombrePactado;

    @Column(name = "unidad_pactada")
    private String unidadPactada;

    @Column(name = "precio_unitario_pactado", columnDefinition = "numeric")
    private BigDecimal precioUnitarioPactado;

    public String nombreRegistrado() {
        return nombrePactado != null ? nombrePactado : producto.getNombre();
    }

    public String unidadRegistrada() {
        return unidadPactada != null ? unidadPactada
                : producto.getUnidadMedida() == null ? null : producto.getUnidadMedida().getNombre();
    }

    public void conservarCondiciones(BigDecimal precioUnitario) {
        nombrePactado = producto.getNombre();
        unidadPactada = producto.getUnidadMedida() == null ? null : producto.getUnidadMedida().getNombre();
        precioUnitarioPactado = precioUnitario;
    }
}
