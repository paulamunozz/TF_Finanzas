package com.upc.cuentix.services;

import com.upc.cuentix.entities.Compra;
import com.upc.cuentix.entities.Cuota;
import com.upc.cuentix.entities.Moneda;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientOverviewService {
  public static final int PAYMENT_PAGE_SIZE = 20;
  private static final int PREVIEW_SIZE = 4;
  private static final String CLIENT_TERMS = """
      select q from Cuota q join fetch q.compra p join fetch p.cuentaCredito a
        join fetch a.moneda join fetch a.negocio
      where a.cliente.usuario.id = :user and a.cliente.estado = true
        and p.fecha is not null
      """;
  private final EntityManager em;

  public Overview load(Integer userId) {
    LocalDate today = LocalDate.now(CutoffService.LIMA);
    List<Cuota> terms = em.createQuery(CLIENT_TERMS + "order by q.fechaVencimiento, q.id", Cuota.class)
        .setParameter("user", userId).getResultList();
    Map<Integer, Balance> balances = new TreeMap<>();
    for (Cuota term : terms) {
      var money = term.getCompra().getCuentaCredito().getMoneda();
      balances.computeIfAbsent(money.getId(), id -> new Balance(money)).add(term, today);
    }
    List<Movement> movements = em.createQuery("""
        select p from Compra p join fetch p.cuentaCredito a join fetch a.moneda join fetch a.negocio
        where a.cliente.usuario.id = :user and a.cliente.estado = true and p.fecha is not null
          and p.totalFinal is not null order by p.fecha desc, p.id desc
        """, Compra.class).setParameter("user", userId).setMaxResults(5).getResultList().stream()
        .map(p -> new Movement(p.getId(), p.getCuentaCredito().getNegocio().getRazonSocial(),
            p.getCuentaCredito().getMoneda().getSimbolo(), p.getFecha(),
            FinancialMath.money(p.getTotalFinal()), p.purchaseMode())).toList();
    var recentPayments = terms.stream().filter(term -> Boolean.TRUE.equals(term.getCancelado()))
        .sorted(Comparator.comparing(Cuota::getFechaPago, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Cuota::getId, Comparator.reverseOrder()))
        .limit(PREVIEW_SIZE).map(ClientOverviewService::payment).toList();
    return new Overview(balances.values().stream().map(Balance::summary).toList(), movements, recentPayments);
  }

  public PaymentPage history(Integer userId, int page) {
    var rows = em.createQuery(CLIENT_TERMS + """
        and q.cancelado = true
        order by q.fechaPago desc nulls last, q.id desc
        """, Cuota.class).setParameter("user", userId).setFirstResult(page * PAYMENT_PAGE_SIZE)
        .setMaxResults(PAYMENT_PAGE_SIZE + 1).getResultList();
    return new PaymentPage(rows.stream().limit(PAYMENT_PAGE_SIZE).map(ClientOverviewService::payment).toList(),
        rows.size() > PAYMENT_PAGE_SIZE);
  }

  private static Payment payment(Cuota term) {
    var purchase = term.getCompra();
    var account = purchase.getCuentaCredito();
    return new Payment(term.getId(), purchase.getId(), term.getNum(),
        account.getNegocio().getRazonSocial(), account.getMoneda().getSimbolo(),
        term.getFechaPago(), paidAmount(term));
  }

  private static BigDecimal paidAmount(Cuota term) {
    return FinancialMath.money(term.getTotal()).add(FinancialMath.money(term.getMoras()));
  }

  private static class Balance {
    final Moneda currency;
    final Map<Integer, Credit> credits = new LinkedHashMap<>();
    BigDecimal scheduled = BigDecimal.ZERO;
    BigDecimal scheduledPaid = BigDecimal.ZERO;
    BigDecimal paid = BigDecimal.ZERO;
    BigDecimal pending = BigDecimal.ZERO;
    BigDecimal overdueAmount = BigDecimal.ZERO;
    int pendingTerms;
    int overdue;
    NextTerm next;

    Balance(Moneda currency) {
      this.currency = currency;
    }

    void add(Cuota term, LocalDate today) {
      var purchase = term.getCompra();
      Credit credit = credits.computeIfAbsent(purchase.getId(), id -> new Credit(purchase));
      BigDecimal amount = FinancialMath.money(term.getTotal());
      scheduled = scheduled.add(amount);
      credit.scheduled = credit.scheduled.add(amount);
      credit.terms++;
      if (Boolean.TRUE.equals(term.getCancelado())) {
        scheduledPaid = scheduledPaid.add(amount);
        paid = paid.add(paidAmount(term));
        credit.scheduledPaid = credit.scheduledPaid.add(amount);
        credit.paidTerms++;
        return;
      }
      var due = InstallmentAmounts.dueDate(term);
      var total = amount.add(InstallmentAmounts.lateAt(term, today));
      pending = pending.add(total);
      pendingTerms++;
      credit.pending = credit.pending.add(total);
      if (due.isBefore(today)) {
        overdue++;
        overdueAmount = overdueAmount.add(total);
        credit.overdue++;
      }
      var obligation = new NextTerm(term.getId(), purchase.getId(), term.getNum(),
          purchase.getCuentaCredito().getNegocio().getRazonSocial(), due,
          ChronoUnit.DAYS.between(today, due), total);
      if (next == null) next = obligation;
      if (credit.next == null) credit.next = obligation;
    }

    CurrencySummary summary() {
      var active = credits.values().stream().filter(credit -> credit.next != null)
          .sorted(Comparator.comparing((Credit credit) -> credit.next.vence())
              .thenComparingInt(credit -> credit.next.id())).toList();
      var completed = credits.size() - active.size();
      var preview = active.isEmpty()
          ? credits.values().stream().sorted(Comparator.comparing((Credit credit) -> credit.purchase.getFecha())
              .thenComparingInt(credit -> credit.purchase.getId()).reversed())
          : active.stream();
      BigDecimal original = credits.values().stream().allMatch(credit -> credit.purchase.getTotalInicial() != null)
          ? credits.values().stream().map(Credit::originalAmount).reduce(BigDecimal.ZERO, BigDecimal::add)
          : null;
      return new CurrencySummary(currency.getId(), currency.getNombre(), currency.getSimbolo(),
          scheduled, scheduledPaid, paid, pending, active.size(), overdue, next, original,
          pendingTerms, overdueAmount, completed, preview.limit(PREVIEW_SIZE).map(Credit::summary).toList());
    }
  }

  private static class Credit {
    final Compra purchase;
    BigDecimal scheduled = BigDecimal.ZERO;
    BigDecimal scheduledPaid = BigDecimal.ZERO;
    BigDecimal pending = BigDecimal.ZERO;
    int terms;
    int paidTerms;
    int overdue;
    NextTerm next;

    Credit(Compra purchase) {
      this.purchase = purchase;
    }

    BigDecimal originalAmount() {
      return purchase.getTotalInicial() == null ? null : FinancialMath.money(purchase.getTotalInicial());
    }

    CreditSummary summary() {
      return new CreditSummary(purchase.getId(), purchase.getCuentaCredito().getNegocio().getRazonSocial(),
          originalAmount(), scheduled, scheduledPaid, pending, terms, paidTerms, overdue,
          next == null ? null : next.vence());
    }
  }

  public record Overview(List<CurrencySummary> saldos, List<Movement> movimientos, List<Payment> pagos) {}
  public record CurrencySummary(int id, String moneda, String simbolo, BigDecimal programado,
      BigDecimal programadoPagado, BigDecimal pagado, BigDecimal pendiente, int creditosActivos,
      int vencidas, NextTerm proxima, BigDecimal montoOriginal, int cuotasPendientes,
      BigDecimal montoVencido, int creditosCompletados, List<CreditSummary> creditos) {}
  public record CreditSummary(int id, String tienda, BigDecimal montoOriginal, BigDecimal programado,
      BigDecimal programadoPagado, BigDecimal pendiente, int cuotasTotales, int cuotasPagadas,
      int vencidas, LocalDate proximaFecha) {}
  public record NextTerm(int id, int compraId, int numero, String tienda, LocalDate vence,
      long dias, BigDecimal importe) {}
  public record Movement(int id, String tienda, String simbolo, LocalDate fecha,
      BigDecimal importe, String modalidad) {}
  public record Payment(int id, int compraId, int numero, String tienda, String simbolo,
      LocalDate fecha, BigDecimal importe) {}
  public record PaymentPage(List<Payment> pagos, boolean haySiguiente) {}
}
