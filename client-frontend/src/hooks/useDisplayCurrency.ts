import { useEffect, useMemo, useState } from 'react';
import { getDisplayExchangeRates, type DisplayExchangeRates } from '../api/product';
import { useLocale, type DisplayCurrency } from '../locale';

const cache = new Map<string, DisplayExchangeRates>();

export function useDisplayCurrency() {
  const { currency, locale } = useLocale();
  const [rates, setRates] = useState(() => cache.get(currency) ?? null);

  useEffect(() => {
    const cached = cache.get(currency);
    if (cached) { setRates(cached); return undefined; }
    let active = true;
    setRates(null);
    getDisplayExchangeRates(currency).then((result) => {
      cache.set(currency, result);
      if (active) setRates(result);
    }).catch(() => { if (active) setRates(null); });
    return () => { active = false; };
  }, [currency]);

  return useMemo(() => {
    const formatter = new Intl.NumberFormat(locale === 'ko' ? 'ko-KR' : locale === 'ja' ? 'ja-JP' : 'en-US', {
      style: 'currency', currency, maximumFractionDigits: currency === 'JPY' || currency === 'KRW' ? 0 : 2,
    });
    return {
      currency,
      effectiveDate: rates?.effectiveDate ?? null,
      convert(value: number, sourceCurrency: DisplayCurrency) {
        if (sourceCurrency === currency) return value;
        const rate = rates?.rates[sourceCurrency];
        return rate === undefined ? null : value * rate;
      },
      format(value: number, sourceCurrency: DisplayCurrency) {
        if (sourceCurrency === currency) return formatter.format(value);
        const rate = rates?.rates[sourceCurrency];
        return rate === undefined ? null : formatter.format(value * rate);
      },
    };
  }, [currency, locale, rates]);
}
