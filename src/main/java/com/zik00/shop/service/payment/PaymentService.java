package com.zik00.shop.service.payment;

import com.zik00.shop.domain.Purchase;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.DeliveryAddress;
import com.zik00.shop.domain.cart.CartItem;
import com.zik00.shop.domain.payment.PaymentTransaction;
import com.zik00.shop.domain.PurchaseFulfillment;
import com.zik00.shop.dto.payment.PaymentItemResponse;
import com.zik00.shop.dto.payment.PaymentMethodResponse;
import com.zik00.shop.dto.payment.PaymentPrepareRequest;
import com.zik00.shop.dto.payment.PaymentPrepareResponse;
import com.zik00.shop.dto.payment.PaymentStartResponse;
import com.zik00.shop.dto.payment.PaymentTestResponse;
import com.zik00.shop.dto.product.ProductDetailResponse;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateRequest;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateResponse;
import com.zik00.shop.repository.DeliveryAddressRepository;
import com.zik00.shop.repository.PurchaseRepository;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.repository.cart.CartRepository;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.DailyDisplayExchangeRateService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@Transactional(readOnly = true)
public class PaymentService {
    private static final int MAX_ITEMS = 50;

    private final AuthenticatedUserService authenticatedUserService;
    private final CartRepository cartRepository;
    private final DeliveryAddressRepository deliveryAddressRepository;
    private final PurchaseRepository purchaseRepository;
    private final PurchaseFulfillmentRepository purchaseFulfillmentRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PendingPaymentStore pendingPaymentStore;
    private final EximbayGateway paymentGateway;
    private final OperatingExchangeRateService exchangeRateService;
    private final DailyDisplayExchangeRateService displayExchangeRateService;
    private final LandedPriceService landedPriceService;
    private final ProductDetailService productDetailService;
    private final long defaultDomesticShippingFeeKrw;
    private final ObjectMapper objectMapper;
    private final SettingEntryRepository settingEntryRepository;

    public PaymentService(
            AuthenticatedUserService authenticatedUserService,
            CartRepository cartRepository,
            DeliveryAddressRepository deliveryAddressRepository,
            PurchaseRepository purchaseRepository,
            PurchaseFulfillmentRepository purchaseFulfillmentRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            PendingPaymentStore pendingPaymentStore,
            EximbayGateway paymentGateway,
            OperatingExchangeRateService exchangeRateService,
            DailyDisplayExchangeRateService displayExchangeRateService,
            LandedPriceService landedPriceService,
            ProductDetailService productDetailService,
            @Value("${shop.pricing.default-domestic-shipping-fee-krw:3000}") long defaultDomesticShippingFeeKrw,
            ObjectMapper objectMapper,
            SettingEntryRepository settingEntryRepository
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.cartRepository = cartRepository;
        this.deliveryAddressRepository = deliveryAddressRepository;
        this.purchaseRepository = purchaseRepository;
        this.purchaseFulfillmentRepository = purchaseFulfillmentRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.pendingPaymentStore = pendingPaymentStore;
        this.paymentGateway = paymentGateway;
        this.exchangeRateService = exchangeRateService;
        this.displayExchangeRateService = displayExchangeRateService;
        this.landedPriceService = landedPriceService;
        this.productDetailService = productDetailService;
        this.defaultDomesticShippingFeeKrw = Math.max(0, defaultDomesticShippingFeeKrw);
        this.objectMapper = objectMapper;
        this.settingEntryRepository = settingEntryRepository;
    }

    public PaymentPrepareResponse prepare(PaymentPrepareRequest request) {
        User user = authenticatedUserService.getCurrentUser();
        List<Long> requestedIds = new ArrayList<>(new LinkedHashSet<>(request.cartItemIds()));
        if (requestedIds.isEmpty() || requestedIds.size() > MAX_ITEMS) {
            throw bad("한 번에 결제할 상품은 1개 이상 50개 이하여야 합니다.");
        }

        List<CartItem> foundItems = cartRepository.findByIdInAndUserId(requestedIds, user.getMemberId());
        Map<Long, CartItem> itemsById = new LinkedHashMap<>();
        foundItems.forEach(item -> itemsById.put(item.getId(), item));
        List<CartItem> items = requestedIds.stream().map(itemsById::get).toList();
        if (items.stream().anyMatch(item -> item == null)) {
            throw bad("선택한 장바구니 상품을 찾을 수 없습니다.");
        }

        String currency = request.paymentCurrency() == null ? "JPY" : request.paymentCurrency();
        String countryCode = request.countryCode() == null ? "JP" : request.countryCode();
        List<PaymentMethodResponse> paymentMethods = paymentMethodsFor(countryCode);

        DeliveryAddress address = deliveryAddressRepository
                .findUserAddress(request.deliveryAddressId(), user.getMemberId())
                .orElseThrow(() -> bad("배송지를 찾을 수 없습니다."));

        List<PendingPaymentStore.PendingItem> pendingItems = new ArrayList<>();
        long productAmount = 0;
        long domesticShippingFee = 0;
        long agencyFee = 0;
        long shippingMin = 0;
        long shippingMax = 0;
        long estimatedShippingFee = 0;
        LinkedHashSet<String> domesticFeeAppliedProducts = new LinkedHashSet<>();

        for (CartItem item : items) {
            ProductDetailResponse detail = productDetailService.findById(item.getProductId()).orElse(null);
            Map<String, String> selectedOptions = readOptions(item.getOptionData());
            // The cart snapshot is the price the customer confirmed after choosing options.
            // Product detail can change or become temporarily unavailable before checkout.
            long sourceUnitPrice = item.getUnitPrice();
            String sourceCurrency = item.getCurrency();
            long sourceDomesticFee = domesticFeeAppliedProducts.add(item.getProductId())
                    ? detail == null ? defaultDomesticShippingFeeKrw : detail.domesticShippingFee()
                    : 0;
            String domesticFeeCurrency = detail == null ? "KRW" : detail.currency();
            long normalizedDomesticFee = sourceCurrency.equalsIgnoreCase(domesticFeeCurrency)
                    ? sourceDomesticFee
                    : toSourceCurrency(sourceDomesticFee, domesticFeeCurrency, sourceCurrency);
            LandedPriceEstimateResponse estimate = landedPriceService.estimate(
                    new LandedPriceEstimateRequest(
                            item.getProductName(), detail == null || detail.category().isBlank() ? "카테고리 미확인" : detail.category(),
                            sourceUnitPrice, sourceCurrency, item.getQuantity(), normalizedDomesticFee,
                            detail == null ? null : detail.weightGrams()
                    )
            );

            long convertedProductPrice = paymentAmount(
                    Math.multiplyExact(sourceUnitPrice, item.getQuantity()), sourceCurrency, currency);
            long convertedDomesticFee = paymentAmount(normalizedDomesticFee, sourceCurrency, currency);
            long convertedAgencyFee = jpyToPayment(estimate.agencyFee(), currency);
            long convertedShippingMin = jpyToPayment(estimate.estimatedInternationalShippingMin(), currency);
            long convertedShippingMax = jpyToPayment(estimate.estimatedInternationalShippingMax(), currency);
            long convertedShippingFee = jpyToPayment(estimate.estimatedInternationalShippingFee(), currency);

            productAmount = Math.addExact(productAmount, convertedProductPrice);
            domesticShippingFee = Math.addExact(domesticShippingFee, convertedDomesticFee);
            agencyFee = Math.addExact(agencyFee, convertedAgencyFee);
            shippingMin = Math.addExact(shippingMin, convertedShippingMin);
            shippingMax = Math.addExact(shippingMax, convertedShippingMax);
            estimatedShippingFee = Math.addExact(estimatedShippingFee, convertedShippingFee);

            pendingItems.add(new PendingPaymentStore.PendingItem(
                    item.getId(), item.getProductId(), item.getProductName(), item.getImageUrl(), item.getSourceUrl(),
                    paymentAmount(sourceUnitPrice, sourceCurrency, currency), item.getQuantity(),
                    convertedProductPrice, selectedOptions,
                    estimate.estimatedWeightMaxGrams(), estimate.estimatedInternationalShippingFee(),
                    sourceUnitPrice, sourceCurrency
            ));
        }
        long totalAmount = Math.addExact(
                Math.addExact(Math.addExact(productAmount, domesticShippingFee), agencyFee),
                estimatedShippingFee
        );
        if (totalAmount <= 0 || totalAmount > Integer.MAX_VALUE) {
            throw bad("결제 금액을 확인해주세요.");
        }

        String paymentId = "payment" + UUID.randomUUID().toString().replace("-", "");
        String orderName = orderName(items);
        pendingPaymentStore.save(new PendingPaymentStore.PendingPayment(
                paymentId, user.getMemberId(), address.getId(), orderName, totalAmount, currency, countryCode,
                pendingItems, productAmount, domesticShippingFee, agencyFee, estimatedShippingFee
        ));

        List<PaymentItemResponse> responses = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            CartItem item = items.get(index);
            PendingPaymentStore.PendingItem pending = pendingItems.get(index);
            responses.add(new PaymentItemResponse(
                    item.getId(), item.getProductId(), item.getProductName(), item.getBrand(), item.getImageUrl(),
                    pending.unitPrice(), item.getQuantity(), pending.subtotal(), pending.selectedOptions()
            ));
        }

        return new PaymentPrepareResponse(
                paymentId, orderName, totalAmount, currency,
                paymentGateway.configured(), paymentGateway.testSimulationEnabled(),
                "EXIMBAY", paymentMethods,
                productAmount, domesticShippingFee, agencyFee, estimatedShippingFee, shippingMin, shippingMax,
                new PaymentPrepareResponse.Address(
                        address.getId(), address.getAddressName(), address.getReceiverName(),
                        address.getReceiverPhone(), address.getZipCode(), address.getProvince(),
                        address.getDetailAddress()
                ),
                responses
        );
    }

    public PaymentStartResponse start(String paymentId, String paymentMethod) {
        User user = authenticatedUserService.getCurrentUser();
        PendingPaymentStore.PendingPayment pending = pendingPaymentStore.find(paymentId)
                .orElseThrow(() -> bad("결제 준비 정보가 만료되었거나 존재하지 않습니다."));
        if (pending.memberId() != user.getMemberId()) throw bad("본인의 결제만 시작할 수 있습니다.");
        if (paymentMethodsFor(pending.countryCode()).stream().noneMatch(method -> method.code().equals(paymentMethod))) {
            throw bad("해당 국가에서 사용할 수 없는 결제수단입니다.");
        }
        return paymentGateway.createRequest(pending, paymentMethod, user.getName(), user.getEmail());
    }

    public String resultUrl(String paymentId, EximbayGateway.PaymentState state, String message) {
        return paymentGateway.clientResultUrl(paymentId, state, message);
    }

    @Transactional
    public synchronized EximbayProcessingResult processEximbayResult(String rawParameters) {
        return processVerifiedResult(paymentGateway.verify(rawParameters), false);
    }

    @Transactional
    public synchronized PaymentTestResponse simulateResult(String paymentId, boolean success) {
        if (!paymentGateway.testSimulationEnabled()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "테스트 결제 기능이 비활성화되어 있습니다.");
        }
        User user = authenticatedUserService.getCurrentUser();
        PendingPaymentStore.PendingPayment pending = pendingPaymentStore.find(paymentId)
                .orElseThrow(() -> bad("결제 준비 정보가 만료되었거나 존재하지 않습니다."));
        if (pending.memberId() != user.getMemberId()) throw bad("본인의 결제만 테스트할 수 있습니다.");

        EximbayGateway.PaymentState state = success
                ? EximbayGateway.PaymentState.PAID : EximbayGateway.PaymentState.FAILED;
        String message = success ? "" : "테스트 결제 실패입니다.";
        EximbayProcessingResult result = processVerifiedResult(new EximbayGateway.Result(
                paymentId, pending.totalAmount(), pending.currency(), state, message
        ), true);
        return new PaymentTestResponse(resultUrl(result.paymentId(), result.state(), result.message()));
    }

    private EximbayProcessingResult processVerifiedResult(EximbayGateway.Result result, boolean simulated) {
        if (purchaseRepository.existsByOrderNumber(result.paymentId())) {
            return new EximbayProcessingResult(
                    result.paymentId(), EximbayGateway.PaymentState.PAID, result.message()
            );
        }
        PendingPaymentStore.PendingPayment pending = pendingPaymentStore.find(result.paymentId())
                .orElseThrow(() -> bad("결제 준비 정보가 만료되었거나 존재하지 않습니다."));
        if (result.amount() != pending.totalAmount()
                || !result.currency().equalsIgnoreCase(pending.currency())) {
            throw bad("엑심베이 결제 금액 또는 통화가 주문 정보와 일치하지 않습니다.");
        }

        if (result.state() != EximbayGateway.PaymentState.PAID) {
            return new EximbayProcessingResult(result.paymentId(), result.state(), result.message());
        }
        if (purchaseRepository.existsByOrderNumberAndMemberId(result.paymentId(), pending.memberId())) {
            pendingPaymentStore.delete(result.paymentId());
            return new EximbayProcessingResult(result.paymentId(), result.state(), "");
        }

        String completedStatus = simulated ? "테스트 결제완료" : "결제완료";
        List<Purchase> purchases = pending.items().stream().map(item -> new Purchase(
                0L, pending.memberId(), result.paymentId(), item.productName(), item.quantity(),
                Math.toIntExact(item.subtotal()), completedStatus, LocalDate.now()
        )).toList();
        purchaseRepository.saveAll(purchases);
        for (int index = 0; index < purchases.size(); index++) {
            Purchase purchase = purchases.get(index);
            purchaseFulfillmentRepository.save(new PurchaseFulfillment(
                    purchase.getPurchaseId(), pending.items().get(index).imageUrl(),
                    pending.items().get(index).estimatedPackedWeightGrams(),
                    pending.items().get(index).chargedShippingFeeJpy(),
                    pending.items().get(index).sourceUrl(), pending.items().get(index).sourceUnitPrice(),
                    pending.items().get(index).sourceCurrency(), pending.currency()
            ));
        }
        if (!paymentTransactionRepository.existsByOrderNumber(result.paymentId())) {
            paymentTransactionRepository.save(new PaymentTransaction(
                    result.paymentId(), pending.memberId(), result.amount(), result.currency(),
                    simulated ? "TEST_PAID" : "PAID"
            ));
        }
        List<Long> cartItemIds = pending.items().stream().map(PendingPaymentStore.PendingItem::cartItemId).toList();
        cartRepository.deleteAll(cartRepository.findByIdInAndUserId(cartItemIds, pending.memberId()));
        pendingPaymentStore.delete(result.paymentId());
        return new EximbayProcessingResult(result.paymentId(), result.state(), "");
    }

    private String orderName(List<CartItem> items) {
        String value = items.getFirst().getProductName();
        if (items.size() > 1) value += " 외 " + (items.size() - 1) + "건";
        return value.length() > 35 ? value.substring(0, 35) : value;
    }

    private Map<String, String> readOptions(String value) {
        try {
            Map<?, ?> parsed = objectMapper.readValue(value, Map.class);
            Map<String, String> result = new LinkedHashMap<>();
            parsed.forEach((key, option) -> result.put(String.valueOf(key), String.valueOf(option)));
            return result;
        } catch (JacksonException exception) {
            return Map.of();
        }
    }

    private long toJpy(long amount, String currency) {
        try {
            return exchangeRateService.toJpy(amount, currency);
        } catch (IllegalStateException exception) {
            throw bad(exception.getMessage());
        }
    }

    private List<PaymentMethodResponse> paymentMethodsFor(String countryCode) {
        SettingEntry setting = settingEntryRepository
                .findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD")
                .stream()
                .filter(SettingEntry::isActive)
                .filter(item -> item.getCode().equalsIgnoreCase(countryCode))
                .findFirst()
                .orElse(null);
        if (setting == null) return paymentGateway.paymentMethods();
        String configured = readOptions(setting.getFieldData()).getOrDefault("paymentMethods", "");
        Set<String> allowed = new LinkedHashSet<>(List.of(configured.split(",")));
        return paymentGateway.supportedPaymentMethods().stream()
                .filter(method -> allowed.contains(method.code()))
                .toList();
    }

    private long paymentAmount(long amount, String sourceCurrency, String paymentCurrency) {
        try {
            return displayExchangeRateService.convert(amount, sourceCurrency, paymentCurrency);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw bad(exception.getMessage());
        }
    }

    private long jpyToPayment(long amount, String paymentCurrency) {
        return paymentAmount(amount, "JPY", paymentCurrency);
    }

    private long toSourceCurrency(long amount, String fromCurrency, String targetCurrency) {
        if (fromCurrency.equalsIgnoreCase(targetCurrency)) return amount;
        if ("KRW".equalsIgnoreCase(fromCurrency) && "JPY".equalsIgnoreCase(targetCurrency)) {
            return toJpy(amount, "KRW");
        }
        if ("JPY".equalsIgnoreCase(fromCurrency) && "KRW".equalsIgnoreCase(targetCurrency)) {
            throw bad("국내 배송비 통화를 상품 통화로 변환할 수 없습니다.");
        }
        throw bad("지원하지 않는 배송비 통화입니다.");
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public record EximbayProcessingResult(
            String paymentId,
            EximbayGateway.PaymentState state,
            String message
    ) {}
}
