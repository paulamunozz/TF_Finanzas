package com.upc.cuentix.repositories;

import com.upc.cuentix.entities.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompraRepository extends JpaRepository<Compra, Integer> {
    List<Compra> findAllByCuentaCredito_Negocio_Id(Integer negocioId);
    List<Compra> findAllByCuentaCredito_Cliente_Id(Integer clienteId);
    List<Compra> findAllByCuentaCredito_Cliente_IdAndFechaIsNotNullAndTotalFinalIsNotNullOrderByFechaDescIdDesc(Integer clienteId);
    List<Compra> findAllByCuentaCredito_Id(Integer cuentaCreditoId);

    Optional<Compra> findByCuentaCredito_IdAndClaveConfirmacion(Integer accountId, UUID key);

    @Query("""
        select c from Compra c join fetch c.cuentaCredito a join fetch a.moneda
        where a.negocio.id = :business and c.fecha >= :start and c.fecha < :end and c.totalFinal is not null
            and (c.contadoCredito = false or c.modalidad = 'cash')
        """)
    List<Compra> cashSales(@Param("business") Integer businessId, @Param("start") LocalDate start,
        @Param("end") LocalDate end);

    @Query("""
        select count(c) from Compra c where c.cuentaCredito.id = :account and c.fecha is not null
            and (c.contadoCredito = false or c.modalidad = 'cash')
        """)
    long countCompletedCashSales(@Param("account") Integer accountId);
}
