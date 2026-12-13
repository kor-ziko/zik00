package com.zik00.shop.service.product.pricing;

import com.zik00.shop.dto.product.pricing.LandedPriceEstimateRequest;
import com.zik00.shop.service.payment.OperatingExchangeRateService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LandedPriceServiceTest {

    @Test
    void adminAgencyRateAppliesWithoutChangingTheExistingShippingCalculation() {
        OperatingExchangeRateService exchangeRate = mock(OperatingExchangeRateService.class);
        when(exchangeRate.toJpy(anyLong(), anyString())).thenAnswer(call -> call.getArgument(0));
        InternationalShippingEstimator shipping = mock(InternationalShippingEstimator.class);
        when(shipping.estimate(anyString(), anyString(), anyInt(), isNull())).thenReturn(
                new InternationalShippingEstimator.Estimate(null, 500, true, 1000, 1000, 2860, 2860, "배송비"));
        var settings = mock(com.zik00.shop.service.marketplace.MarketplacePurchaseOptionsService.class);
        when(settings.pricing(BigDecimal.ZERO, 0, 0)).thenReturn(
                new com.zik00.shop.service.marketplace.MarketplacePurchaseOptionsService.Pricing(
                        new BigDecimal("0.05"), 0, 0));
        LandedPriceService service = new LandedPriceService(exchangeRate, shipping, BigDecimal.ZERO);
        service.marketplaceOptions(settings);

        var result = service.estimate(new LandedPriceEstimateRequest("상품", "신발", 10000, "JPY", 1, 0, null));
        assertThat(result.agencyFee()).isEqualTo(500);
        assertThat(result.payableNow()).isEqualTo(13360);
        assertThat(result.estimatedInternationalShippingFee()).isEqualTo(2860);
    }

    @Test
    void excludesImportTaxesFromAmountPaidNow() {
        OperatingExchangeRateService exchangeRate = mock(OperatingExchangeRateService.class);
        when(exchangeRate.currentRate()).thenReturn(new BigDecimal("0.11"));
        when(exchangeRate.toJpy(anyLong(), anyString())).thenAnswer(invocation ->
                BigDecimal.valueOf((long) invocation.getArgument(0)).multiply(new BigDecimal("0.11"))
                        .setScale(0, java.math.RoundingMode.CEILING).longValueExact());
        InternationalShippingEstimator shipping = mock(InternationalShippingEstimator.class);
        when(shipping.estimate(anyString(), anyString(), anyInt(), isNull())).thenReturn(
                new InternationalShippingEstimator.Estimate(null, 500, true, 1_000, 1_000, 2_860, 2_860, "테스트 배송비")
        );
        LandedPriceService service = new LandedPriceService(exchangeRate, shipping, BigDecimal.ZERO);

        var result = service.estimate(new LandedPriceEstimateRequest(
                "가죽 스니커즈", "패션의류 > 신발", 200_000, "KRW", 1, 0, null
        ));

        assertThat(result.payableNow()).isEqualTo(24_860);
        assertThat(result.notices()).anyMatch(notice -> notice.contains("수취인이"));
    }
}
