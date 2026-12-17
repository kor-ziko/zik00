package com.zik00.shop.service.product.pricing;

import com.zik00.shop.dto.product.pricing.LandedPriceEstimateRequest;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateResponse;
import com.zik00.shop.service.payment.OperatingExchangeRateService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LandedPriceService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.mypage.MemberBenefitsService membership;
    private com.zik00.shop.service.marketplace.MarketplacePurchaseOptionsService marketplaceOptions;

    @org.springframework.beans.factory.annotation.Autowired
    void marketplaceOptions(com.zik00.shop.service.marketplace.MarketplacePurchaseOptionsService marketplaceOptions) {
        this.marketplaceOptions = marketplaceOptions;
    }
    private final OperatingExchangeRateService exchangeRateService;
    private final InternationalShippingEstimator shippingEstimator;
    private final BigDecimal agencyFeeRate;

    public LandedPriceService(
            OperatingExchangeRateService exchangeRateService,
            InternationalShippingEstimator shippingEstimator,
            @Value("${shop.pricing.agency-fee-rate:0}") BigDecimal agencyFeeRate
    ) {
        this.exchangeRateService = exchangeRateService;
        this.shippingEstimator = shippingEstimator;
        this.agencyFeeRate = agencyFeeRate == null ? BigDecimal.ZERO : agencyFeeRate.max(BigDecimal.ZERO);
    }

    public LandedPriceEstimateResponse estimate(LandedPriceEstimateRequest request) {
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        if (!List.of("KRW", "JPY").contains(currency)) throw bad("KRW 또는 JPY 상품만 계산할 수 있습니다.");

        long sourceProductPrice = Math.multiplyExact(request.unitPrice(), request.quantity());
        long convertedProductPrice = operatingJpy(sourceProductPrice, currency);
        long convertedLocalFee = operatingJpy(request.localDistributionFee(), currency);
        BigDecimal activeAgencyFeeRate = marketplaceOptions == null ? agencyFeeRate
                : marketplaceOptions.pricing(agencyFeeRate, 0).agencyFeeRate();
        long agencyFee = ceil(BigDecimal.valueOf(convertedProductPrice).multiply(activeAgencyFeeRate));
        if(membership!=null)agencyFee=membership.discountedAgencyFee(agencyFee);
        InternationalShippingEstimator.Estimate shipping = shippingEstimator.estimate(
                request.productName(), request.category(), request.quantity(), request.productWeightGrams()
        );
        long estimatedShippingFee = midpoint(shipping.minimumPriceJpy(), shipping.maximumPriceJpy());
        long serviceAmount = Math.addExact(Math.addExact(convertedProductPrice, convertedLocalFee), agencyFee);
        long payableNow = Math.addExact(serviceAmount, estimatedShippingFee);

        return new LandedPriceEstimateResponse(
                sourceProductPrice, currency, exchangeRateService.currentRate(), convertedProductPrice,
                convertedLocalFee, agencyFee, payableNow, "예상 범위 · 입고 후 실측 확정",
                shipping.productWeightGrams(), shipping.packagingWeightGrams(), shipping.weightEstimated(),
                shipping.minimumWeightGrams(), shipping.maximumWeightGrams(),
                shipping.minimumPriceJpy(), shipping.maximumPriceJpy(), estimatedShippingFee,
                Math.addExact(serviceAmount, shipping.minimumPriceJpy()),
                Math.addExact(serviceAmount, shipping.maximumPriceJpy()),
                shipping.basis(),
                List.of(
                        "예상 국제배송비는 최초 결제에 포함되며 입고 후 실측 차액은 추가 청구 또는 환불됩니다.",
                        "일본 수입 관세와 소비세는 결제 금액에 포함되지 않으며 수취인이 통관 또는 배송 과정에서 별도로 납부합니다."
                )
        );
    }

    private long operatingJpy(long amount, String currency) {
        try {
            return exchangeRateService.toJpy(amount, currency);
        } catch (IllegalStateException exception) {
            throw bad(exception.getMessage());
        }
    }

    private long ceil(BigDecimal value) {
        return value.setScale(0, RoundingMode.CEILING).longValueExact();
    }

    private long midpoint(long minimum, long maximum) {
        return BigDecimal.valueOf(minimum).add(BigDecimal.valueOf(maximum))
                .divide(new BigDecimal("2"), 0, RoundingMode.CEILING).longValueExact();
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
