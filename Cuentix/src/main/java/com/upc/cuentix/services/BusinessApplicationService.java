package com.upc.cuentix.services;

import com.upc.cuentix.config.ResourceAccess;
import com.upc.cuentix.dto.UnidadMedidaDTO;
import com.upc.cuentix.entities.*;
import com.upc.cuentix.repositories.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service
@Transactional
public class BusinessApplicationService {
  private final ResourceAccess access;
  private final CuentaCreditoRepository accounts;
  private final ClienteRepository clients;
  private final NegocioRepository businesses;
  private final ProductoRepository products;
  private final CompraRepository purchases;
  private final CuotaRepository installments;
  private final ItemRepository items;
  private final TasaRepository rates;
  private final MonedaRepository currencies;
  private final UnidadMedidaRepository units;
  private final EntityManager em;
  private final GroupedPaymentService groupedPayments;

  public BusinessApplicationService(
      ResourceAccess access,
      CuentaCreditoRepository accounts,
      ClienteRepository clients,
      NegocioRepository businesses,
      ProductoRepository products,
      CompraRepository purchases,
      CuotaRepository installments,
      ItemRepository items,
      TasaRepository rates,
      MonedaRepository currencies,
      UnidadMedidaRepository units,
      EntityManager em,
      GroupedPaymentService groupedPayments) {
    this.access = access;
    this.accounts = accounts;
    this.clients = clients;
    this.businesses = businesses;
    this.products = products;
    this.purchases = purchases;
    this.installments = installments;
    this.items = items;
    this.rates = rates;
    this.currencies = currencies;
    this.units = units;
    this.em = em;
    this.groupedPayments = groupedPayments;
  }

  public record Context(String id, String name) {}

  public record CurrencyOption(Integer id, String nombre, String simbolo, String code) {}

  public record ClientView(
      String id,
      String dni,
      String name,
      String currency,
      double compensatoryRate,
      String rateType,
      String ratePeriod,
      String capitalizationPeriod,
      double lateRate,
      String lateRateType,
      int maxMonths,
      double creditLine,
      int cutOffDay,
      int paymentDay,
      String cutoffTime,
      Double usedCredit, Boolean active, Integer currencyId) {}

  public record ProductView(
      Integer id, String name, String unit, double cashPrice, double creditPrice,
      String description, String brand, String supplier, String imageUrl, Boolean installmentsAllowed,
      Boolean active, Integer unitId) {}

  public record PurchasedProduct(String name, Integer quantity, String unit, BigDecimal unitPrice) {}

  public record PurchaseView(
      String id,
      String accountId,
      String clientId,
      String clientName,
      String businessId,
      String currency,
      String purchaseDate,
      double principal,
      double graceInterest,
      String mode,
      int installments,
      List<PurchasedProduct> products) {}

  public record PaymentView(
      String id,
      String purchaseId,
      String clientId,
      String businessId,
      double lateAnnualRate,
      String purchaseDate,
      int number,
      int totalInstallments,
      String dueDate,
      double interest,
      double amortization,
      double installmentAmount,
      int lateDays,
      double lateAmount,
      boolean cancelled,
      String paidAt,
      List<PurchasedProduct> products) {}

  public record PaymentRequest(String paidAt, String businessId, BigDecimal amount) {}

  public record ItemRequest(Integer productId, Integer quantity) {}

  public record PurchaseRequest(
      Integer accountId,
      Integer months,
      String mode,
      String purchaseDate,
      String purchaseTime,
      List<ItemRequest> items, PurchaseQuote expected, UUID requestKey) {}

  private ResponseStatusException missing() {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso no encontrado");
  }

  private Negocio business(HttpSession session) {
    Integer id = (Integer) session.getAttribute("usuarioId");
    return businesses.findAll().stream()
        .filter(
            n ->
                Boolean.TRUE.equals(n.getEstado())
                    && n.getUsuario() != null
                    && n.getUsuario().getId().equals(id))
        .findFirst()
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seleccione una cuenta de negocio"));
  }

  public Context context(HttpSession s) {
    Negocio n = business(s);
    return new Context(n.getId().toString(), n.getRazonSocial());
  }

  @Transactional(readOnly = true)
  public List<CurrencyOption> currencyOptions() {
    return currencies.findAll(Sort.by("id")).stream()
        .map(m -> new CurrencyOption(m.getId(), m.getNombre(), m.getSimbolo(), currencyCode(m)))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<UnidadMedidaDTO> unitOptions() {
    return units.findAll(Sort.by("id")).stream()
        .map(u -> new UnidadMedidaDTO(u.getId(), u.getNombre()))
        .toList();
  }

  static String currency(CuentaCredito c) {
    return currencyCode(c.getMoneda());
  }

  private static String currencyCode(Moneda moneda) {
    String v = moneda.getSimbolo();
    return "S/".equals(v) || "S/.".equals(v)
        ? "PEN"
        : "$".equals(v) ? "USD" : moneda.getNombre();
  }

  private Tasa rate(CuentaCredito c, boolean late) {
    return rates.getTasaByCuentaCredito_IdAndNomrmalMoratoria(c.getId(), late);
  }

  private ClientView client(CuentaCredito c) {
    Tasa r = rate(c, false), m = rate(c, true);
    Cliente u = c.getCliente();
    return new ClientView(
        c.getId().toString(),
        u.getUsuario().getCodigo(),
        u.getNombre() + " " + u.getApellido(),
        currency(c),
        r == null
            ? 0
            : (Boolean.TRUE.equals(r.getNominalEfectiva())
                ? (Math.pow(1 + FinancialMath.annual(r), 1.0 / 12) - 1) * 100
                : r.getPorcentaje() * 30 / r.getPeriodicidad() * 100),
        r != null && Boolean.TRUE.equals(r.getNominalEfectiva()) ? "TE" : "TN",
        "Mensual",
        r != null && Double.valueOf(1).equals(r.getCapitalizacion()) ? "Diaria" : "Mensual",
        m == null
            ? 0
            : (Boolean.TRUE.equals(m.getNominalEfectiva())
                    ? FinancialMath.annual(m)
                    : m.getPorcentaje() * 360 / m.getPeriodicidad())
                * 100,
        m != null && Boolean.TRUE.equals(m.getNominalEfectiva()) ? "TE" : "TN",
        c.getMaxMeses(),
        c.getLimite(),
        c.getDiaCorte(),
        c.getDiaPago(), c.getHoraCorte() == null ? null : c.getHoraCorte().toString(),
        c.getDeuda(), c.getEstado(), c.getMoneda().getId());
  }

  public List<ClientView> clients() { return clients(false); }

  public List<ClientView> clients(boolean includeInactive) {
    return accounts.findAll().stream()
        .filter(
            c -> (includeInactive || Boolean.TRUE.equals(c.getEstado())) && access.ownsBusiness(c.getNegocio().getId()))
        .map(this::client)
        .toList();
  }

  public ClientView client(Integer id) {
    access.account(id);
    return client(accounts.findById(id).orElseThrow(this::missing));
  }

  private void apply(ClientView d, CuentaCredito c) {
    if (d.maxMonths() < 1
        || d.maxMonths() > 120
        || !Double.isFinite(d.creditLine())
        || d.creditLine() <= 0
        || d.cutOffDay() < 1
        || d.cutOffDay() > 31
        || d.paymentDay() < 1
        || d.paymentDay() > 31) throw new IllegalArgumentException("Condiciones invalidas");
    if (c.getDeuda() != null && d.creditLine() < c.getDeuda())
      throw new IllegalArgumentException("La linea no cubre la deuda");
    c.setMaxMeses(d.maxMonths());
    c.setLimite(d.creditLine());
    c.setDiaCorte(d.cutOffDay());
    c.setDiaPago(d.paymentDay());
    if (d.cutoffTime() != null) c.setHoraCorte(d.cutoffTime().isBlank() ? null : LocalTime.parse(d.cutoffTime()));
  }

  private void writeRate(
      CuentaCredito c, double percentage, String type, String period, String cap, boolean late) {
    if (!Double.isFinite(percentage) || percentage < 0 || !("TE".equals(type) || "TN".equals(type)))
      throw new IllegalArgumentException("Tasa invalida");
    Tasa t = rate(c, late);
    if (t == null) t = new Tasa();
    t.setCuentaCredito(c);
    t.setNomrmalMoratoria(late);
    t.setPorcentaje(percentage / 100);
    t.setNominalEfectiva("TE".equals(type));
    t.setPeriodicidad("Anual".equals(period) ? 360.0 : "Diaria".equals(period) ? 1.0 : 30.0);
    t.setCapitalizacion("Diaria".equals(cap) ? 1.0 : 30.0);
    rates.save(t);
  }

  public ClientView createClient(ClientView d, HttpSession session) {
    Cliente u = clients.findByUsuario_Codigo(d.dni());
    if (u == null || !Boolean.TRUE.equals(u.getEstado()))
      throw new IllegalArgumentException("El cliente debe registrarse primero con su DNI");
    CuentaCredito c = new CuentaCredito();
    c.setCliente(u);
    c.setNegocio(business(session));
    c.setEstado(true);
    c.setDeuda(0.0);
    c.setMoneda(findCurrency(d));
    apply(d, c);
    c = accounts.save(c);
    writeRate(
        c, d.compensatoryRate(), d.rateType(), d.ratePeriod(), d.capitalizationPeriod(), false);
    writeRate(c, d.lateRate(), d.lateRateType(), "Anual", "Diaria", true);
    return client(c);
  }

  private Moneda findCurrency(ClientView d) {
    var match = d.currencyId() != null
        ? currencies.findById(d.currencyId())
        : currencies.findAll(Sort.by("id")).stream()
            .filter(m -> currencyCode(m).equals(d.currency()) || m.getNombre().equals(d.currency())
                || ("PEN".equals(d.currency()) && m.getSimbolo().startsWith("S/")))
            .findFirst();
    return match.orElseThrow(() -> new IllegalArgumentException("Moneda no configurada"));
  }

  public ClientView updateClient(Integer id, ClientView d) {
    access.account(id);
    CuentaCredito c = groupedPayments.lockAccount(id);
    if (!c.getCliente().getUsuario().getCodigo().equals(d.dni()))
      throw new IllegalArgumentException("El DNI de la cuenta no se modifica");
    boolean sameCurrency = d.currencyId() != null
        ? d.currencyId().equals(c.getMoneda().getId())
        : currency(c).equals(d.currency());
    if (!sameCurrency)
      throw new IllegalArgumentException("La moneda requiere una cuenta nueva");
    apply(d, c);
    writeRate(
        c, d.compensatoryRate(), d.rateType(), d.ratePeriod(), d.capitalizationPeriod(), false);
    writeRate(c, d.lateRate(), d.lateRateType(), "Anual", "Diaria", true);
    return client(accounts.save(c));
  }

  public void deleteClient(Integer id) {
    access.account(id);
    CuentaCredito c = groupedPayments.lockAccount(id);
    if (c.getDeuda() > 0)
      throw new IllegalArgumentException("No puede desactivar una cuenta con deuda");
    c.setEstado(false);
    accounts.save(c);
  }

  private ProductView product(Producto p) {
    UnidadMedida unit = p.getUnidadMedida();
    return new ProductView(
        p.getId(),
        p.getNombre(),
        unit == null ? null : unit.getNombre(),
        p.getPrecioContado(),
        p.getPrecioLista(), p.getDescripcion(), p.getMarca(), p.getProovedor(), p.getImagenURL(),
        p.getPagoCuotas(), p.getEstado(), unit == null ? null : unit.getId());
  }

  public List<ProductView> catalog(HttpSession s) {
    Integer id = business(s).getId();
    return products.findByNegocio_IdAndEstado(id, true).stream().map(this::product).toList();
  }

  public List<ProductView> allProducts(HttpSession s) {
    return products.findByNegocio_Id(business(s).getId()).stream().map(this::product).toList();
  }

  public ClientView activateAccount(Integer id) {
    access.account(id);
    var account = em.find(CuentaCredito.class,id,LockModeType.PESSIMISTIC_WRITE);
    if (!Boolean.TRUE.equals(account.getCliente().getEstado())) throw new IllegalArgumentException("Cliente inactivo");
    account.setEstado(true);
    return client(account);
  }

  public ProductView activateProduct(Integer id) {
    access.product(id);
    var product=products.findById(id).orElseThrow(this::missing);
    product.setEstado(true);
    return product(product);
  }

  public ProductView createProduct(ProductView d, HttpSession s) {
    Producto p = new Producto();
    p.setNegocio(business(s));
    p.setDescripcion("");
    p.setMarca("");
    p.setProovedor("");
    p.setImagenURL("");
    p.setEstado(true);
    return saveProduct(p, d);
  }

  public ProductView updateProduct(Integer id, ProductView d) {
    access.product(id);
    return saveProduct(products.findById(id).orElseThrow(this::missing), d);
  }

  private ProductView saveProduct(Producto p, ProductView d) {
    if (d.name() == null
        || d.name().isBlank()
        || !Double.isFinite(d.cashPrice())
        || !Double.isFinite(d.creditPrice())
        || d.cashPrice() <= 0
        || d.creditPrice() <= 0) throw new IllegalArgumentException("Producto invalido");
    var unit = (d.unitId() != null
        ? units.findById(d.unitId())
        : units.findFirstByNombreIgnoreCaseOrderById(d.unit()))
        .orElseThrow(() -> new IllegalArgumentException("Unidad no configurada"));
    if (d.creditPrice() < d.cashPrice()) throw new IllegalArgumentException("El precio a crédito debe cubrir el precio contado");
    if (d.description() != null) p.setDescripcion(d.description().trim());
    if (d.brand() != null) p.setMarca(d.brand().trim());
    if (d.supplier() != null) p.setProovedor(d.supplier().trim());
    if (d.imageUrl() != null) {
      String url = d.imageUrl().trim();
      if (!url.isEmpty() && !(url.startsWith("https://") || url.startsWith("http://")))
        throw new IllegalArgumentException("Ingrese una URL de imagen HTTP o HTTPS");
      p.setImagenURL(url);
    }
    if (d.installmentsAllowed() != null) p.setPagoCuotas(d.installmentsAllowed());
    else if (p.getId() == null) p.setPagoCuotas(true);
    p.setNombre(d.name().trim());
    p.setUnidadMedida(unit);
    p.setPrecioContado(d.cashPrice());
    p.setPrecioLista(d.creditPrice());
    return product(products.save(p));
  }

  public void deleteProduct(Integer id) {
    access.product(id);
    Producto p = products.findById(id).orElseThrow(this::missing);
    p.setEstado(false);
    products.save(p);
  }

  private List<PurchasedProduct> productList(Compra c) {
    return items.findByCompra_Id(c.getId()).stream()
        .map(
            i ->
                new PurchasedProduct(
                    i.nombreRegistrado(),
                    i.getCantidad(),
                    i.unidadRegistrada(),
                    i.getPrecioUnitarioPactado()))
        .toList();
  }

  private double zero(Double d) {
    return d == null ? 0 : d;
  }

  private PurchaseView purchase(Compra c) {
    CuentaCredito a = c.getCuentaCredito();
    return new PurchaseView(
        c.getId().toString(),
        a.getId().toString(),
        a.getId().toString(),
        a.getCliente().getNombre() + " " + a.getCliente().getApellido(),
        a.getNegocio().getId().toString(),
        currency(a),
        c.getFecha() == null ? null : c.getFecha().toString(),
        zero(c.getTotalInicial()),
        c.isCash() ? 0 : FinancialMath.money(zero(c.getTotalGracia()) - zero(c.getTotalInicial())).doubleValue(),
        c.purchaseMode(),
        c.isCash() || c.getNumMeses() == null ? 0 : c.getNumMeses(),
        productList(c));
  }

  public record CashSalesTotal(Integer currencyId, String currency, long count, BigDecimal total) {}

  @Transactional(readOnly = true)
  public List<CashSalesTotal> cashSalesSummary(YearMonth month, HttpSession session) {
    var totals = new TreeMap<Integer, CashSalesTotal>();
    for (Compra sale : purchases.cashSales(
        business(session).getId(), month.atDay(1), month.plusMonths(1).atDay(1))) {
      Moneda currency = sale.getCuentaCredito().getMoneda();
      var amount = FinancialMath.money(sale.getTotalFinal());
      totals.merge(currency.getId(), new CashSalesTotal(currency.getId(), currencyCode(currency), 1, amount),
          (a, b) -> new CashSalesTotal(a.currencyId(), a.currency(), a.count() + b.count(), a.total().add(b.total())));
    }
    return List.copyOf(totals.values());
  }

  public List<PurchaseView> purchases() {
    return purchases.findAll().stream()
        .filter(c -> access.ownsBusiness(c.getCuentaCredito().getNegocio().getId()))
        .map(this::purchase)
        .toList();
  }

  public PurchaseView purchase(Integer id) {
    access.purchase(id);
    return purchase(purchases.findById(id).orElseThrow(this::missing));
  }

  public PaymentView quoteForReport(Cuota q) {
    return payment(q);
  }

  private PaymentView payment(Cuota q) {
    return payment(q, LocalDate.now(ZoneId.of("America/Lima")));
  }

  PaymentView payment(Cuota q, LocalDate reference) {
    Compra c = q.getCompra();
    CuentaCredito a = c.getCuentaCredito();
    LocalDate due = InstallmentAmounts.dueDate(q);
    LocalDate today =
        Boolean.TRUE.equals(q.getCancelado()) && q.getFechaPago() != null
            ? q.getFechaPago()
            : reference;
    int days = Math.max(0, FinancialMath.commercialDays(due, today));
    double annual = zero(c.getTasaMora()) * 100;
    double mora =
        Boolean.TRUE.equals(q.getCancelado())
            ? zero(q.getMoras())
            : InstallmentAmounts.lateAt(q, today).doubleValue();
    return new PaymentView(
        q.getId().toString(),
        c.getId().toString(),
        a.getId().toString(),
        a.getNegocio().getId().toString(),
        annual,
        c.getFecha().toString(),
        q.getNum(),
        c.getNumMeses(),
        due.toString(),
        zero(q.getIntereses()),
        FinancialMath.money(zero(q.getTotal()) - zero(q.getIntereses())).doubleValue(),
        zero(q.getTotal()),
        days,
        mora,
        Boolean.TRUE.equals(q.getCancelado()),
        q.getFechaPago() == null ? null : q.getFechaPago().toString(),
        productList(c));
  }

  public List<PaymentView> payments(Integer clientId, Integer purchaseId) {
    if (clientId != null) access.account(clientId);
    if (purchaseId != null) access.purchase(purchaseId);
    return installments.findAll().stream()
        .filter(q -> access.ownsBusiness(q.getCompra().getCuentaCredito().getNegocio().getId()))
        .filter(q -> clientId == null || q.getCompra().getCuentaCredito().getId().equals(clientId))
        .filter(q -> purchaseId == null || q.getCompra().getId().equals(purchaseId))
        .map(this::payment)
        .toList();
  }

  public PaymentView paymentQuote(Integer id, LocalDate paidAt) {
    Cuota q = installments.findById(id).orElseThrow(this::missing);
    access.purchase(q.getCompra().getId());
    if (paidAt.isBefore(q.getCompra().getFecha()) || paidAt.isAfter(LocalDate.now(ZoneId.of("America/Lima"))))
      throw new IllegalArgumentException("Fecha de pago inválida");
    return payment(q, paidAt);
  }

  public PaymentView payment(Integer id) {
    Cuota q = installments.findById(id).orElseThrow(this::missing);
    access.purchase(q.getCompra().getId());
    return payment(q);
  }

  public PaymentView cancel(Integer id, PaymentRequest d) {
    Cuota q = installments.findById(id).orElseThrow(this::missing);
    access.purchase(q.getCompra().getId());
    if (d.paidAt() == null) throw new IllegalArgumentException("Indique fecha");
    groupedPayments.confirmLegacy(q, LocalDate.parse(d.paidAt()), d.amount());
    return payment(q);
  }

  public com.upc.cuentix.dto.CompraDTO finalizeDraft(Integer id) {
    access.purchase(id);
    Compra draft = purchases.findById(id).orElseThrow(this::missing);
    CuentaCredito account = lockPurchaseAccount(draft.getCuentaCredito().getId());
    em.refresh(draft, LockModeType.PESSIMISTIC_WRITE);
    if (draft.getFecha() != null) throw new IllegalArgumentException("Compra ya finalizada");
    List<Item> draftItems = items.findByCompra_Id(id);
    List<ItemRequest> rows = draft.isCash()
        ? quantitiesOf(draftItems).entrySet().stream()
            .map(entry -> new ItemRequest(entry.getKey(), entry.getValue())).toList()
        : draftItems.stream().map(i -> new ItemRequest(i.getProducto().getId(), i.getCantidad())).toList();
    var request = new PurchaseRequest(account.getId(), draft.isCash() ? Integer.valueOf(0) : draft.getNumMeses(),
        draft.purchaseMode(), LocalDate.now(CutoffService.LIMA).toString(), null, rows, null, null);
    savePurchase(request, prepare(request, account, quantitiesFrom(rows)), draft);
    var result = new com.upc.cuentix.dto.CompraDTO();
    result.setId(draft.getId());
    result.setCcId(draft.getCuentaCredito().getId());
    result.setFecha(java.sql.Date.valueOf(draft.getFecha()));
    result.setTotalInicial(draft.getTotalInicial());
    result.setTotalFinal(draft.getTotalFinal());
    result.setIntereses(draft.getIntereses());
    result.setInteresesGracia(
        FinancialMath.money(draft.getTotalGracia() - draft.getTotalInicial()).doubleValue());
    result.setMoras(draft.getMoras());
    result.setNumMeses(draft.getNumMeses());
    result.setContadoCredito(draft.getContadoCredito());
    result.setFinalCuotas(draft.getFinalCuotas());
    result.setTasa(draft.getTasa());
    result.setTasaMora(draft.getTasaMora());
    return result;
  }

  public PurchaseView createPurchase(PurchaseRequest d) {
    CuentaCredito account = lockPurchaseAccount(d.accountId());
    var quantities = quantitiesFrom(d.items());
    boolean cash = "cash".equals(d.mode());
    if ((cash && d.requestKey() == null) || (d.requestKey() != null && d.expected() == null))
      throw new IllegalArgumentException("Indique la cotización y la clave de confirmación");
    if (cash) validateCashMonths(d);
    if (d.requestKey() != null) {
      var previous = purchases.findByCuentaCredito_IdAndClaveConfirmacion(d.accountId(), d.requestKey());
      if (previous.isPresent()) return replayPurchase(previous.get(), d, quantities);
    }
    return savePurchase(d, prepare(d, account, quantities), null);
  }

  public record PurchaseQuote(LocalDate cutoff, LocalDate paymentDay, LocalDate firstDue,
      double principal, double graceInterest, double total, Double availableBefore, Double availableAfter,
      double annualRate, List<FinancialMath.Term> schedule, String currency) {}
  private record Prepared(CuentaCredito account, List<Item> items, int months, LocalDateTime purchasedAt,
      double tea, double late, boolean effectiveLate, PurchaseQuote quote) {}

  public PurchaseQuote quotePurchase(PurchaseRequest d) {
    return prepare(d, lockPurchaseAccount(d.accountId()), quantitiesFrom(d.items())).quote();
  }

  private CuentaCredito lockPurchaseAccount(Integer id) {
    access.account(id);
    CuentaCredito account = groupedPayments.lockAccount(id);
    access.business(account.getNegocio().getId());
    return account;
  }

  private static Map<Integer, Integer> quantitiesFrom(List<ItemRequest> rows) {
    if (rows == null || rows.isEmpty()) throw new IllegalArgumentException("Indique los productos");
    var quantities = new LinkedHashMap<Integer, Integer>();
    for (ItemRequest row : rows) {
      if (row == null || row.productId() == null || row.quantity() == null || row.quantity() < 1
          || quantities.putIfAbsent(row.productId(), row.quantity()) != null)
        throw new IllegalArgumentException("Ítem inválido o duplicado");
    }
    return quantities;
  }

  private static Map<Integer, Integer> quantitiesOf(List<Item> rows) {
    var quantities = new LinkedHashMap<Integer, Integer>();
    for (Item row : rows) {
      int product = row.getProducto().getId();
      long quantity = (long) quantities.getOrDefault(product, 0) + row.getCantidad();
      if (quantity > Integer.MAX_VALUE || row.getCantidad() < 1)
        throw new IllegalArgumentException("Cantidad inválida");
      quantities.put(product, (int) quantity);
    }
    return quantities;
  }

  private static LocalTime requestedTime(PurchaseRequest d) {
    if (d.purchaseTime() == null || d.purchaseTime().isBlank()) return null;
    LocalTime time = LocalTime.parse(d.purchaseTime());
    return "cash".equals(d.mode()) ? time.withNano(0) : time.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
  }

  private PurchaseView replayPurchase(Compra sale, PurchaseRequest d, Map<Integer, Integer> quantities) {
    LocalTime time = requestedTime(d);
    if (!sale.purchaseMode().equals(d.mode()) || !sale.getFecha().toString().equals(d.purchaseDate())
        || (time != null && !time.equals(sale.getHoraCompra()))
        || Double.compare(sale.getTotalFinal(), d.expected().total()) != 0
        || !currency(sale.getCuentaCredito()).equals(d.expected().currency())
        || !quantitiesOf(items.findByCompra_Id(sale.getId())).equals(quantities))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La clave de confirmación ya corresponde a otra compra");
    if (!sale.isCash() && (!Objects.equals(sale.getNumMeses(), requestedCreditMonths(d))
        || Double.compare(sale.getTasa(), d.expected().annualRate()) != 0
        || !Objects.equals(sale.getFechaCorte(), d.expected().cutoff())))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La clave de confirmación ya corresponde a otra compra");
    return purchase(sale);
  }

  private static void validateCashMonths(PurchaseRequest d) {
    if (d.months() != null && d.months() != 0)
      throw new IllegalArgumentException("La compra al contado tiene cero cuotas");
  }

  private static int requestedCreditMonths(PurchaseRequest d) {
    return "single".equals(d.mode()) ? 1 : Objects.requireNonNullElse(d.months(), 0);
  }

  private Prepared prepare(PurchaseRequest d, CuentaCredito a, Map<Integer, Integer> quantities) {
    if (!Boolean.TRUE.equals(a.getEstado()) || !Boolean.TRUE.equals(a.getCliente().getEstado()))
      throw new IllegalArgumentException("Cuenta inactiva");
    boolean cash = "cash".equals(d.mode());
    int months = cash ? 0 : requestedCreditMonths(d);
    if (cash) validateCashMonths(d);
    else if (d.mode() == null
        || !Set.of("single", "installments").contains(d.mode())
        || months < 1
        || months > a.getMaxMeses()) throw new IllegalArgumentException("Plazo invalido");
    if (d.purchaseDate() == null) throw new IllegalArgumentException("Indique fecha");
    LocalDate date = LocalDate.parse(d.purchaseDate());
    LocalDateTime now = LocalDateTime.now(CutoffService.LIMA);
    if (date.isAfter(now.toLocalDate()))
      throw new IllegalArgumentException("Fecha futura");
    LocalTime time = requestedTime(d);
    if (time == null) time = date.equals(now.toLocalDate()) ? now.toLocalTime() : LocalTime.MIDNIGHT;
    LocalDateTime purchasedAt = date.atTime(time);
    if (purchasedAt.isAfter(now)) throw new IllegalArgumentException("La compra está en el futuro");
    List<Item> selected = new ArrayList<>();
    BigDecimal principal = BigDecimal.ZERO;
    for (var row : quantities.entrySet()) {
      Producto product = products.findById(row.getKey()).orElseThrow(this::missing);
      if (!Boolean.TRUE.equals(product.getEstado())
          || !product.getNegocio().getId().equals(a.getNegocio().getId()))
        throw new IllegalArgumentException("Producto no autorizado");
      if ("installments".equals(d.mode()) && !Boolean.TRUE.equals(product.getPagoCuotas()))
        throw new IllegalArgumentException("El producto admite pago al contado o pago único a crédito");
      Double price = cash ? product.getPrecioContado() : product.getPrecioLista();
      if (price == null || !Double.isFinite(price) || price <= 0)
        throw new IllegalArgumentException("El producto no tiene un precio válido para la modalidad");
      BigDecimal unitPrice = BigDecimal.valueOf(price);
      principal = principal.add(unitPrice.multiply(BigDecimal.valueOf(row.getValue())));
      Item i = new Item();
      i.setProducto(product);
      i.setCantidad(row.getValue());
      i.conservarCondiciones(unitPrice);
      selected.add(i);
    }
    principal = principal.setScale(2, java.math.RoundingMode.HALF_UP);
    if (cash) {
      double total = principal.doubleValue();
      if (!Double.isFinite(total) || total <= 0) throw new IllegalArgumentException("Importe al contado inválido");
      var quote = new PurchaseQuote(null, null, null, total, 0, total, null, null, 0, List.of(), currency(a));
      return new Prepared(a, selected, 0, purchasedAt, 0, 0, false, quote);
    }
    double tea = FinancialMath.annual(rate(a, false));
    Tasa lateRate = rate(a, true);
    if (lateRate == null) throw new IllegalArgumentException("Tasa moratoria no configurada");
    FinancialMath.annual(lateRate);
    double late =
        Boolean.TRUE.equals(lateRate.getNominalEfectiva())
            ? FinancialMath.annual(lateRate)
            : lateRate.getPorcentaje() * 360 / lateRate.getPeriodicidad();
    LocalDate cutoff = FinancialMath.cutoffDate(purchasedAt, a.getDiaCorte(), a.getHoraCorte());
    LocalDate start = FinancialMath.paymentDate(cutoff, a.getDiaCorte(), a.getDiaPago());
    double grace =
        FinancialMath.compound(
            principal.doubleValue(), tea, FinancialMath.commercialDays(date, start));
    List<FinancialMath.Term> terms =
        "single".equals(d.mode())
            ? List.of(
                new FinancialMath.Term(
                    FinancialMath.money(grace),
                    FinancialMath.money(grace - principal.doubleValue()),
                    principal))
            : FinancialMath.french(grace, tea, months);
    double total =
        terms.stream()
            .map(FinancialMath.Term::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .doubleValue();
    if (FinancialMath.money(total).compareTo(FinancialMath.money(a.getLimite()).subtract(FinancialMath.money(a.getDeuda()))) > 0)
      throw new IllegalArgumentException(
          "La compra supera la linea disponible, incluidos intereses");
    double available = FinancialMath.money(a.getLimite() - a.getDeuda()).doubleValue();
    var quote = new PurchaseQuote(cutoff, start, "single".equals(d.mode()) ? start : FinancialMath.monthlyDue(start, 1, a.getDiaPago()),
        principal.doubleValue(), FinancialMath.money(grace - principal.doubleValue()).doubleValue(),
        total, available, FinancialMath.money(available - total).doubleValue(), tea, terms, currency(a));
    return new Prepared(a, selected, months, purchasedAt, tea, late, Boolean.TRUE.equals(lateRate.getNominalEfectiva()), quote);
  }

  private PurchaseView savePurchase(PurchaseRequest d, Prepared prepared, Compra draft) {
    var quote = prepared.quote();
    boolean cash = "cash".equals(d.mode());
    if (d.expected() != null && (d.expected().total() != quote.total()
        || (cash ? !quote.currency().equals(d.expected().currency())
            : !Objects.equals(d.expected().availableAfter(), quote.availableAfter())
                || d.expected().annualRate() != quote.annualRate()
                || !quote.firstDue().equals(d.expected().firstDue()) || !quote.cutoff().equals(d.expected().cutoff()))))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Las condiciones cambiaron. Vuelva a cotizar.");
    var a = prepared.account();
    var terms = quote.schedule();
    var total = quote.total();
    Compra c = draft == null ? new Compra() : draft;
    c.setCuentaCredito(a);
    c.setFecha(prepared.purchasedAt().toLocalDate());
    c.setHoraCompra(prepared.purchasedAt().toLocalTime());
    c.setFechaCorte(quote.cutoff());
    c.setDiaPagoPactado(cash ? null : a.getDiaPago());
    c.setDiaCortePactado(cash ? null : a.getDiaCorte());
    c.setHoraCortePactada(cash ? null : a.getHoraCorte());
    c.setModalidad(d.mode());
    c.setMoraEfectiva(prepared.effectiveLate());
    c.setContadoCredito(!cash);
    c.setClaveConfirmacion(d.requestKey());
    c.setNumMeses(prepared.months());
    c.setTasa(prepared.tea());
    c.setTasaMora(prepared.late());
    c.setTotalInicial(quote.principal());
    c.setTotalGracia(quote.principal() + quote.graceInterest());
    c.setIntereses(FinancialMath.money(total - quote.principal()).doubleValue());
    c.setTotalFinal(total);
    c.setMoras(0.0);
    c.setFinalCuotas(false);
    c = purchases.save(c);
    if (draft == null || !cash) {
      if (draft != null) items.deleteAll(items.findByCompra_Id(c.getId()));
      for (Item i : prepared.items()) {
        i.setCompra(c);
        items.save(i);
      }
    } else {
      var selected = new HashMap<Integer, Item>();
      for (Item i : prepared.items()) selected.put(i.getProducto().getId(), i);
      for (Item i : items.findByCompra_Id(c.getId())) {
        Item original = selected.get(i.getProducto().getId());
        i.setNombrePactado(original.getNombrePactado());
        i.setUnidadPactada(original.getUnidadPactada());
        i.setPrecioUnitarioPactado(original.getPrecioUnitarioPactado());
      }
    }
    if (cash) return purchase(c);
    for (int n = 0; n < terms.size(); n++) {
      var term = terms.get(n);
      Cuota q = new Cuota();
      q.setCompra(c);
      q.setNum(n + 1);
      q.setFechaVencimiento(
          java.sql.Date.valueOf("single".equals(d.mode()) ? quote.paymentDay() : FinancialMath.monthlyDue(quote.paymentDay(), n + 1, a.getDiaPago())));
      q.setIntereses(term.interest().doubleValue());
      q.setMoras(0.0);
      q.setTotal(term.amount().doubleValue());
      q.setCancelado(false);
      installments.save(q);
    }
    a.setDeuda(FinancialMath.money(a.getDeuda() + total).doubleValue());
    accounts.save(a);
    return purchase(c);
  }
}
