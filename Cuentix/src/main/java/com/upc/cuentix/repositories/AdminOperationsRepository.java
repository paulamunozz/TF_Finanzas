package com.upc.cuentix.repositories;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AdminOperationsRepository {
  private static final int PAGE_SIZE = 20;
  private static final String USER_NAME = "coalesce(n.razon_social, c.nombre || ' ' || c.apellido, u.codigo)";
  private static final String PORTFOLIO = """
      from cuota q join compra p on p.id_compra = q.compra_id
      join cuenta_credito a on a.id_cc = p.cc_id
      join cliente c on c.id_cliente = a.cliente_id
      join negocio n on n.id_negocio = a.negocio_id
      join moneda m on m.id_moneda = a.moneda_id
      where p.fecha is not null
      """;
  private static final String TERM_STATE = """
      case when q.cancelado = true then 'pagada'
           when q.fecha_vencimiento < :hoy then 'vencida' else 'pendiente' end
      """;

  private final NamedParameterJdbcTemplate db;

  public Overview overview(LocalDate today) {
    var dates = Map.of("hoy", Date.valueOf(today), "inicio", Date.valueOf(today.withDayOfMonth(1)));
    var totals = db.queryForObject("""
        select (select count(*) from usuario where estado = true) as usuarios,
         (select count(*) from negocio where estado = true) as negocios,
         count(distinct case when q.cancelado = false then p.id_compra end) as creditos,
         count(case when q.cancelado = false then 1 end) as pendientes,
         count(case when q.cancelado = false and q.fecha_vencimiento < :hoy then 1 end) as vencidas
        """ + PORTFOLIO, dates, (r, n) -> new Totals(r.getLong("usuarios"), r.getLong("negocios"),
            r.getLong("creditos"), r.getLong("pendientes"), r.getLong("vencidas")));
    var balances = db.query("""
        select m.nombre, m.simbolo,
          sum(case when q.cancelado = false then cast(q.total as decimal(38,2)) else 0 end) pendiente,
          sum(case when q.cancelado = true and q.fecha_pago >= :inicio and q.fecha_pago <= :hoy
             then cast(q.total as decimal(38,2)) + cast(q.moras as decimal(38,2)) else 0 end) cobrado
        """ + PORTFOLIO + " group by m.id_moneda, m.nombre, m.simbolo order by m.id_moneda",
        dates, (r, n) -> new CurrencyBalance(r.getString("nombre"), r.getString("simbolo"),
            r.getBigDecimal("pendiente"), r.getBigDecimal("cobrado")));
    var receipts = db.query("""
        select r.id, r.fecha_pago, n.razon_social, m.simbolo, sum(d.capital + d.interes + d.mora) importe
        from recibo_pago r join detalle_pago d on d.recibo_id = r.id
        join cuenta_credito a on a.id_cc = r.cuenta_id join negocio n on n.id_negocio = a.negocio_id
        join moneda m on m.id_moneda = a.moneda_id
        group by r.id, r.fecha_pago, n.razon_social, m.simbolo
        order by r.fecha_pago desc, r.id desc limit 5
        """, Map.of(), (r, n) -> new Receipt(r.getInt("id"), r.getDate("fecha_pago").toLocalDate(),
            r.getString("razon_social"), r.getString("simbolo"), r.getBigDecimal("importe")));
    return new Overview(totals, balances, receipts);
  }

  public Page<User> users(String search, int role, String status, boolean newest, int page) {
    String sort = newest ? "u.id_usuario desc" : "lower(" + USER_NAME + "), u.id_usuario";
    var result = db.query("select u.id_usuario, u.codigo, u.rol_id, u.estado, n.id_negocio, "
        + USER_NAME + " as nombre, " + """
        (select count(*) from cuenta_credito a where a.estado = true
          and (a.cliente_id = c.id_cliente or a.negocio_id = n.id_negocio)) as acuerdos
        from usuario u left join cliente c on c.usuario_id = u.id_usuario
        left join negocio n on n.usuario_id = u.id_usuario
        where (:rol = 0 or u.rol_id = :rol)
          and (:estado = 'todos' or (:estado = 'activo' and u.estado = true)
               or (:estado = 'inactivo' and coalesce(u.estado, false) = false))
          and (:busqueda = '' or position(:busqueda in lower(u.codigo)) > 0
        """ + " or position(:busqueda in lower(" + USER_NAME + ")) > 0) order by " + sort
        + " limit :limite offset :inicio",
        Map.of("busqueda", search, "rol", role, "estado", status, "limite", PAGE_SIZE + 1,
            "inicio", page * PAGE_SIZE),
        (r, n) -> new User(r.getInt("id_usuario"), r.getString("nombre"), r.getString("codigo"),
            r.getInt("rol_id"), r.getBoolean("estado"), r.getObject("id_negocio", Integer.class),
            r.getLong("acuerdos")));
    return page(result, page);
  }

  public Page<Term> terms(String search, String status, boolean newest, int page, LocalDate today) {
    String sort = newest ? "vencimiento desc, id desc" : "vencimiento, id";
    var rows = db.query("""
        select * from (
          select q.id_cuota as id, p.id_compra as compra, q.num, cast(q.fecha_vencimiento as date) vencimiento,
            q.fecha_pago, c.nombre || ' ' || c.apellido cliente, n.razon_social negocio,
            m.simbolo, cast(q.total as decimal(38,2)) total,
        """ + TERM_STATE + " as estado " + PORTFOLIO + """
        ) cuotas
        where (:estado = 'todas' or estado = :estado) and (:busqueda = ''
          or position(:busqueda in lower(cliente)) > 0 or position(:busqueda in lower(negocio)) > 0)
        order by
        """ + sort + " limit :limite offset :inicio",
        Map.of("hoy", Date.valueOf(today), "busqueda", search, "estado", status,
            "limite", PAGE_SIZE + 1, "inicio", page * PAGE_SIZE),
        (r, n) -> new Term(r.getInt("id"), r.getInt("compra"), r.getInt("num"),
            r.getDate("vencimiento").toLocalDate(), r.getObject("fecha_pago", LocalDate.class),
            r.getString("cliente"), r.getString("negocio"), r.getString("simbolo"),
            r.getBigDecimal("total"), r.getString("estado")));
    return page(rows, page);
  }

  private static <T> Page<T> page(List<T> rows, int index) {
    return new Page<>(rows.stream().limit(PAGE_SIZE).toList(), index, rows.size() > PAGE_SIZE);
  }

  public record Page<T>(List<T> items, int pagina, boolean siguiente) {}
  public record Overview(Totals indicadores, List<CurrencyBalance> importes, List<Receipt> cobros) {}
  public record Totals(long usuarios, long negocios, long creditos, long pendientes, long vencidas) {}
  public record CurrencyBalance(String moneda, String simbolo, BigDecimal pendiente, BigDecimal cobrado) {}
  public record Receipt(int id, LocalDate fecha, String negocio, String simbolo, BigDecimal importe) {}
  public record User(int id, String nombre, String codigo, int rol, boolean activo, Integer negocioId, long acuerdos) {}
  public record Term(int id, int compra, int num, LocalDate vencimiento, LocalDate fechaPago, String cliente,
      String negocio, String simbolo, BigDecimal total, String estado) {}
}
