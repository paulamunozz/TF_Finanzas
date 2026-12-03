export interface Product {
  name: string;
  quantity: number;
  unit: string;
  unitPrice?: number | null;
}

export interface Installment {
  purchaseId: string;
  businessId: string;
  lateAnnualRate: number;
  id: string;
  clientId: string;
  purchaseDate: string;
  number: number;
  totalInstallments: number;
  dueDate: string;
  interest: number;
  amortization: number;
  installmentAmount: number;
  lateDays: number;
  lateAmount: number;
  cancelled: boolean;
  paidAt?: string;
  products: Product[];
}

export type PurchaseMode = 'cash' | 'single' | 'installments';

export interface PurchaseSchedule {
  id: string;
  accountId: string;
  clientId: string;
  clientName: string;
  businessId: string;
  currency: string;
  purchaseDate: string | null;
  principal: number;
  graceInterest: number;
  mode: PurchaseMode;
  installments: number;
  products: Product[];
}
