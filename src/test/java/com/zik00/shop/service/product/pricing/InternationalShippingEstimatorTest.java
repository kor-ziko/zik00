package com.zik00.shop.service.product.pricing;

import com.zik00.shop.service.payment.OperatingExchangeRateService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InternationalShippingEstimatorTest {
    @Test
    void usesCrawledWeightOtherwiseCategoryMaximum() {
        OperatingExchangeRateService rates = mock(OperatingExchangeRateService.class);
        when(rates.toJpy(anyLong(), eq("KRW"))).thenAnswer(call -> call.<Long>getArgument(0));
        InternationalShippingEstimator estimator = new InternationalShippingEstimator(rates);

        var known = estimator.estimate("운동화", "신발", 1, 900);
        var unknown = estimator.estimate("운동화", "신발", 1, null);

        assertThat(known.maximumWeightGrams()).isEqualTo(1_600);
        assertThat(known.weightEstimated()).isFalse();
        assertThat(unknown.maximumWeightGrams()).isEqualTo(2_700);
        assertThat(unknown.weightEstimated()).isTrue();
    }
}
