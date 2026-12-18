import {uiText} from "../i18n/text";
import type { Product } from '../data';
import { getCsrfToken } from './auth';

export type LandedPriceEstimate = {
  sourceProductPrice: number;
  sourceCurrency: 'KRW' | 'JPY';
  operatingExchangeRate: number;
  convertedProductPrice: number;
  convertedLocalDistributionFee: number;
  agencyFee: number;
  payableNow: number;
  internationalShippingStatus: string;
  productWeightGrams: number | null;
  packagingWeightGrams: number;
  weightEstimated: boolean;
  estimatedWeightMinGrams: number;
  estimatedWeightMaxGrams: number;
  estimatedInternationalShippingMin: number;
  estimatedInternationalShippingMax: number;
  estimatedInternationalShippingFee: number;
  estimatedTotalCostMin: number | null;
  estimatedTotalCostMax: number | null;
  shippingEstimationBasis: string;
  notices: string[];
};

export type OperatingExchangeRate = {
  sourceCurrency: 'KRW';
  targetCurrency: 'JPY';
  rate: number;
  customsRateFrom: string | null;
  customsRateTo: string | null;
  stale: boolean;
};

export type DisplayExchangeRates = {
  targetCurrency: string;
  effectiveDate: string;
  rates: Record<'KRW' | 'JPY', number>;
};

export type DeliveryEstimate = {
  minimumDays: number;
  maximumDays: number;
  stages: Array<{
    code: string;
    label: string;
    minimumDays: number;
    maximumDays: number;
  }>;
  basis: string;
};

let operatingRateCache: OperatingExchangeRate | null = null;
let operatingRateRequest: Promise<OperatingExchangeRate> | null = null;


export function getOperatingExchangeRate() {
  if (operatingRateCache) return Promise.resolve(operatingRateCache);
  if (!operatingRateRequest) {
    operatingRateRequest = fetch('/api/products/pricing/rate', { headers: { Accept: 'application/json' } })
      .then((response) => {
        if (!response.ok) throw new Error(uiText("운영환율을 불러오지 못했습니다."));
        return response.json() as Promise<OperatingExchangeRate>;
      })
      .then((result) => {
        operatingRateCache = result;
        return result;
      })
      .finally(() => { operatingRateRequest = null; });
  }
  return operatingRateRequest;
}

export async function getDisplayExchangeRates(targetCurrency: string) {
  const response = await fetch(`/api/products/pricing/display-rates?target=${encodeURIComponent(targetCurrency)}`, {
    headers: { Accept: 'application/json' },
  });
  if (!response.ok) throw new Error(uiText("표시 환율을 불러오지 못했습니다."));
  return response.json() as Promise<DisplayExchangeRates>;
}

export async function getProductDetail(productId: string, signal?: AbortSignal) {
  const response = await fetch(`/api/products/${encodeURIComponent(productId)}`, {
    headers: { Accept: 'application/json' },
    signal,
  });
  if (response.status === 404) return null;
  if (!response.ok) {
    throw new Error(uiText("상품 정보를 불러오지 못했습니다."));
  }
  return response.json() as Promise<Product>;
}

export async function getDeliveryEstimate(input: {
  productName: string;
  category: string;
  sourceUrl?: string;
}, signal?: AbortSignal) {
  const params = new URLSearchParams({
    productName: input.productName,
    category: input.category,
  });
  if (input.sourceUrl) params.set('sourceUrl', input.sourceUrl);
  const response = await fetch(`/api/products/delivery/estimate?${params.toString()}`, {
    headers: { Accept: 'application/json' },
    signal,
  });
  if (!response.ok) throw new Error(uiText("예상 배송일을 계산하지 못했습니다."));
  return response.json() as Promise<DeliveryEstimate>;
}


export async function getLandedPriceEstimate(input: {
  productName: string;
  category: string;
  unitPrice: number;
  currency: 'KRW' | 'JPY';
  quantity: number;
  localDistributionFee: number;
  productWeightGrams?: number | null;
}, signal?: AbortSignal) {
  const csrf = await getCsrfToken();
  const response = await fetch('/api/products/pricing/estimate', {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(input),
    signal,
  });
  if (!response.ok) throw new Error(uiText("예상 결제 금액을 계산하지 못했습니다."));
  return response.json() as Promise<LandedPriceEstimate>;
}
