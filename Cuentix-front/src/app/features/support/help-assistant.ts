import { ChangeDetectionStrategy, Component, signal } from '@angular/core';

const topics = [
  {
    label: 'Crear una cuenta',
    question: '¿Cómo creo una cuenta e inicio sesión?',
    answer: 'Selecciona Crear cuenta e introduce tu DNI de ocho dígitos y una contraseña de al menos ocho caracteres. Después, usa tu DNI para ingresar como cliente. El administrador habilita el acceso de los comercios con su RUC.',
  },
  {
    label: 'Habilitar un crédito',
    question: '¿Cómo habilito el crédito para un cliente?',
    answer: 'En Clientes, vincula el DNI de una persona que ya se haya registrado. Configura la moneda, las tasas, el plazo, el límite y los días de corte y pago. Puedes elegir días del 1 al 31. Las compras registradas desde la hora de corte pasan al siguiente ciclo.',
  },
  {
    label: 'Registrar una compra',
    question: '¿Cómo registro una compra?',
    answer: 'Agrega los productos en Catálogo. En Compras, selecciona Registrar compra y elige al cliente, la modalidad, las cantidades y la fecha. Cotiza la compra para revisar el total y las fechas antes de confirmar. El crédito disponible debe cubrir la compra y sus intereses.',
  },
  {
    label: 'Revisar cuotas y pagos',
    question: '¿Dónde reviso las cuotas y cómo registro un pago?',
    answer: 'Si eres cliente, abre Compras para ver tus cuotas y Acuerdos para consultar tus condiciones. Si gestionas un comercio, abre Listados al corte para ver los vencimientos. Desde el cronograma, selecciona Pagar vencimiento e indica la fecha efectiva. Cuentix calcula el total y la mora que corresponda.',
  },
] as const;

@Component({
  selector: 'app-help-assistant',
  templateUrl: './help-assistant.html',
  styleUrl: './help-assistant.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HelpAssistant {
  protected readonly topics = topics;
  protected readonly selectedTopic = signal<(typeof topics)[number] | null>(null);
}
