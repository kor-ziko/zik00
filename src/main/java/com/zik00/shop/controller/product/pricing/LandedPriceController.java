package com.zik00.shop.controller.product.pricing;

import com.zik00.shop.dto.product.pricing.LandedPriceEstimateRequest;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateResponse;
import com.zik00.shop.dto.product.pricing.OperatingExchangeRateResponse;
import com.zik00.shop.dto.product.pricing.DisplayExchangeRatesResponse;
import com.zik00.shop.service.product.pricing.DailyDisplayExchangeRateService;
import com.zik00.shop.service.payment.OperatingExchangeRateService;
import com.zik00.shop.service.product.pricing.JapanCustomsDataService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/products/pricing")
public class LandedPriceController {
    private final LandedPriceService landedPriceService;
    private final OperatingExchangeRateService exchangeRateService;
    private final JapanCustomsDataService customsDataService;
    private final DailyDisplayExchangeRateService displayExchangeRateService;

    public LandedPriceController(
            LandedPriceService landedPriceService,
            OperatingExchangeRateService exchangeRateService,
            JapanCustomsDataService customsDataService,
            DailyDisplayExchangeRateService displayExchangeRateService
    ) {
        this.landedPriceService = landedPriceService;
        this.exchangeRateService = exchangeRateService;
        this.customsDataService = customsDataService;
        this.displayExchangeRateService = displayExchangeRateService;
    }

    @GetMapping("/rate")
    public OperatingExchangeRateResponse rate() {
        JapanCustomsDataService.SnapshotView view = customsDataService.current();
        return new OperatingExchangeRateResponse(
                "KRW", "JPY", exchangeRateService.currentRate(), view.snapshot().rateFrom(),
                view.snapshot().rateTo(), view.stale()
        );
    }

    @GetMapping("/display-rates")
    public DisplayExchangeRatesResponse displayRates(@RequestParam(defaultValue = "JPY") String target) {
        return displayExchangeRateService.ratesFor(target);
    }

    @PostMapping("/estimate")
    public LandedPriceEstimateResponse estimate(@Valid @RequestBody LandedPriceEstimateRequest request) {
        return landedPriceService.estimate(request);
    }
}
