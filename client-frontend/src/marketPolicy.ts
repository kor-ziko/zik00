// Browsing preferences are independent of supported checkout destinations.
// Extend fulfillmentMarkets only after shipping, tax and payment support are ready.
export const fulfillmentMarkets = {
  JP: { currency: 'JPY', countryCode: 'JP' },
} as const;
export const activeCheckoutMarket = fulfillmentMarkets.JP;
export const supportedLanguages = ['ja', 'ko', 'en'] as const;
