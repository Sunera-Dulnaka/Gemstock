export type StoneStatus = "AVAILABLE" | "PENDING" | "SOLD";
export type Clarity = "LOUPE_CLEAN" | "EYE_CLEAN" | "INCLUDED";

export interface Seller {
  id: number;
  email: string;
  name: string;
  businessName?: string;
  currency: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  seller: Seller;
}

export interface Gem {
  id: string;
  name: string;
  family: string;
  prefix: string;
  hex: string;
  colors: string[];
}

export interface Catalog {
  gems: Gem[];
  shapes: string[];
  clarities: { id: Clarity; name: string; hint: string }[];
  treatments: string[];
  labs: string[];
  topOrigins: string[];
  currencies: string[];
  countries: { code: string; name: string }[];
}

export interface Stone {
  id: number;
  code: string;
  gemType: string;
  gemName: string;
  gemHex?: string;
  color?: string;
  shape?: string;
  clarity?: Clarity;
  origin?: string;
  originName?: string;
  treatment?: string;
  weightCt: number;
  pieces: number;
  dimensions?: string;
  certified: boolean;
  certLab?: string;
  certNumber?: string;
  hasCertificate: boolean;
  certificateName?: string;
  certificateType?: string;
  hasPhoto: boolean;
  price: number;
  pricePerCarat?: number;
  costPrice?: number;
  soldPrice?: number;
  currency: string;
  status: StoneStatus;
  soldAt?: string;
  location?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

/** The body sent to create or edit a stone. Numbers travel as strings to keep exact decimals. */
export interface StoneInput {
  code: string;
  gemType: string;
  gemName?: string;
  color?: string;
  shape?: string;
  clarity?: Clarity;
  origin?: string;
  treatment?: string;
  weightCt: string;
  pieces?: number;
  dimensions?: string;
  certified: boolean;
  certLab?: string;
  certNumber?: string;
  price: string;
  costPrice?: string;
  location?: string;
  notes?: string;
}

export interface Suggestion {
  id: number;
  code: string;
  gemName: string;
  color?: string;
  weightCt: number;
  price: number;
  status: StoneStatus;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
  totals: { stones: number; carats: number; value: number };
}

export interface StoneFilters {
  q?: string;
  gemType?: string[];
  status?: StoneStatus[];
  clarity?: Clarity[];
  origin?: string[];
  certified?: boolean;
  minWeight?: string;
  maxWeight?: string;
  minPrice?: string;
  maxPrice?: string;
  sort?: string;
}

export interface Stats {
  currency: string;
  totalStones: number;
  available: number;
  pending: number;
  sold: number;
  certified: number;
  caratsInHand: number;
  inventoryValue: number;
  inventoryCost: number;
  soldRevenue: number;
  soldProfit: number;
  byGem: { gemType: string; gemName: string; hex?: string; inHand: number; sold: number; carats: number; value: number }[];
  salesByMonth: { month: string; stones: number; revenue: number }[];
  recentSales: { id: number; code: string; gemName: string; color?: string; weightCt: number; soldPrice: number; soldAt: string }[];
}

export interface ApiErrorBody {
  status: number;
  message: string;
  fields?: Record<string, string>;
}
