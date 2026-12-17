package com.zik00.admin.service.agency_management.order_products;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.admin.repository.member_management.member_list.MemberListRepository;
import com.zik00.shop.domain.Purchase;
import com.zik00.shop.domain.PurchaseFulfillment;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.Inquiry;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.repository.InquiryRepository;
import com.zik00.shop.service.product.pricing.InternationalShippingEstimator;
import com.zik00.admin.service.settings_management.mail_address_management.ConfiguredMailSenderService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@Transactional(readOnly = true)
public class OrderProductService {
    private static final Logger log = LoggerFactory.getLogger(OrderProductService.class);
    public static final Set<String> ORDER_STATUSES = Set.of(
            "결제완료", "테스트 결제완료", "상품 주문중", "낙찰완료", "국내 배송중", "국내 입고완료",
            "추가결제대기", "국제 배송중", "배송완료", "취소", "구매완료", "구매보류", "검수완료", "검수보류", "포장중"
    );

    private final com.zik00.admin.service.agency_management.warehouse.WarehouseService warehouseService;
    private final AgencyOrderRepository orderRepository;
    private final MemberListRepository memberRepository;
    private final PurchaseFulfillmentRepository fulfillmentRepository;
    private final InquiryRepository inquiryRepository;
    private final InternationalShippingEstimator shippingEstimator;
    private final ConfiguredMailSenderService mailSenderService;

    public OrderProductService(AgencyOrderRepository orderRepository, MemberListRepository memberRepository,
            PurchaseFulfillmentRepository fulfillmentRepository, InquiryRepository inquiryRepository,
            InternationalShippingEstimator shippingEstimator, ConfiguredMailSenderService mailSenderService, com.zik00.admin.service.agency_management.warehouse.WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
        this.orderRepository = orderRepository;
        this.memberRepository = memberRepository;
        this.fulfillmentRepository = fulfillmentRepository;
        this.inquiryRepository = inquiryRepository;
        this.shippingEstimator = shippingEstimator;
        this.mailSenderService = mailSenderService;
    }

    public List<OrderProductResponse> findAll() {
        List<Purchase> purchases = orderRepository.findAllProducts();
        Map<Long, User> members = memberRepository.findAllById(
                purchases.stream().map(Purchase::getMemberId).distinct().toList()
        ).stream().collect(Collectors.toMap(User::getMemberId, Function.identity()));
        Map<Long, PurchaseFulfillment> fulfillments = fulfillmentMap(purchases);
        return purchases.stream().map(purchase -> toResponse(
                purchase, members.get(purchase.getMemberId()), fulfillments.get(purchase.getPurchaseId())
        )).toList();
    }

    public List<OrderProductResponse> search(String query, String type) {
        if (!Set.of("ALL", "PURCHASE", "DELIVERY").contains(type)) {
            throw new IllegalArgumentException("주문서 대행 유형을 확인해 주세요.");
        }
        if ("DELIVERY".equals(type)) return List.of();
        String text = query == null ? "" : query.strip().toLowerCase(java.util.Locale.ROOT);
        var matches = text.isEmpty() ? Set.<Long>of() : warehouseService.matchingPurchaseIds(text);
        String numberKey = com.zik00.shop.domain.warehouse.WarehouseOrder.key(text);
        return findAll().stream().filter(item -> text.isEmpty() || matches.contains(item.purchaseId())
                || (item.orderNumber() + " " + item.productName() + " " + item.memberName() + " "
                    + item.memberId() + " " + item.trackingNumber() + " " + item.sourceUrl())
                    .toLowerCase(java.util.Locale.ROOT).contains(text)
                || (!numberKey.isEmpty() && item.trackingNumber() != null
                    && com.zik00.shop.domain.warehouse.WarehouseOrder.key(item.trackingNumber()).contains(numberKey)))
                .toList();
    }

    @Transactional
    public OrderProductResponse updateStatus(long purchaseId, String orderStatus) {
        String normalized = orderStatus == null ? "" : orderStatus.trim();
        if (!Set.of("상품 주문중", "구매보류", "취소").contains(normalized)) throw new IllegalArgumentException("구매·입고·검수·포장·배송은 해당 작업 화면에서 처리해 주세요.");
        if (!ORDER_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("지원하지 않는 주문 상태입니다.");
        }
        Purchase purchase = orderRepository.findById(purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("주문 상품을 찾을 수 없습니다."));
        PurchaseFulfillment fulfillment = fulfillmentRepository.findById(purchaseId).orElse(null);
        if (fulfillment != null && fulfillment.hasPendingExtraPayment()
                && Set.of("국제 배송중", "배송완료").contains(normalized)) {
            throw new IllegalArgumentException("추가 배송비 결제 전에는 국제배송을 시작할 수 없습니다.");
        }
        if (Set.of("국제 배송중", "배송완료").contains(normalized)) warehouseService.dispatchForPurchase(purchaseId);
        purchase.changeOrderStatus(normalized);
        User member = memberRepository.findById(purchase.getMemberId()).orElse(null);
        return toResponse(purchase, member, fulfillment);
    }

    @Transactional
    public OrderProductResponse updateTrackingNumber(long purchaseId, String trackingNumber) {
        Purchase purchase = orderRepository.findById(purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("주문 상품을 찾을 수 없습니다."));
        PurchaseFulfillment fulfillment = fulfillmentRepository.findById(purchaseId)
                .orElseGet(() -> new PurchaseFulfillment(purchaseId, null));
        fulfillment.changeTrackingNumber(trackingNumber);
        fulfillmentRepository.save(fulfillment);
        return toResponse(purchase, memberRepository.findById(purchase.getMemberId()).orElse(null), fulfillment);
    }

    @Transactional
    public OrderProductResponse updateActualWeight(long purchaseId, int grams) {
        Purchase purchase = orderRepository.findById(purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("주문 상품을 찾을 수 없습니다."));
        PurchaseFulfillment fulfillment = fulfillmentRepository.findById(purchaseId)
                .orElseGet(() -> new PurchaseFulfillment(purchaseId, null));
        boolean notify = fulfillment.recordActualWeight(grams, shippingEstimator.priceForPackedWeight(grams));
        fulfillmentRepository.save(fulfillment);
        User member = memberRepository.findById(purchase.getMemberId()).orElse(null);
        if (fulfillment.hasPendingExtraPayment()) purchase.changeOrderStatus("추가결제대기");
        else if ("추가결제대기".equals(purchase.getOrderStatus())) purchase.changeOrderStatus("국내 입고완료");
        if (notify && member != null) notifyExtraPayment(purchase, member, fulfillment.getExtraShippingFeeJpy());
        return toResponse(purchase, member, fulfillment);
    }

    @Transactional
    public OrderProductResponse markExtraPaymentPaid(long purchaseId) {
        Purchase purchase = orderRepository.findById(purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("주문 상품을 찾을 수 없습니다."));
        PurchaseFulfillment fulfillment = fulfillmentRepository.findById(purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));
        fulfillment.markExtraPaymentPaid();
        if ("추가결제대기".equals(purchase.getOrderStatus())) purchase.changeOrderStatus("국내 입고완료");
        return toResponse(purchase, memberRepository.findById(purchase.getMemberId()).orElse(null), fulfillment);
    }

    private Map<Long, PurchaseFulfillment> fulfillmentMap(List<Purchase> purchases) {
        if (purchases.isEmpty()) return Map.of();
        return fulfillmentRepository.findByPurchaseIdIn(
                purchases.stream().map(Purchase::getPurchaseId).toList()
        ).stream().collect(Collectors.toMap(PurchaseFulfillment::getPurchaseId, Function.identity()));
    }

    private OrderProductResponse toResponse(Purchase purchase, User member, PurchaseFulfillment fulfillment) {
        String memberName = member == null || member.getName() == null || member.getName().isBlank()
                ? "회원 #" + purchase.getMemberId() : member.getName();
        return new OrderProductResponse(
                purchase.getPurchaseId(), purchase.getOrderNumber(), purchase.getMemberId(), memberName,
                purchase.getProductName(), purchase.getQuantity(), purchase.getPaymentAmount(),
                fulfillment == null || fulfillment.getPaymentCurrency() == null
                        ? "JPY" : fulfillment.getPaymentCurrency(),
                fulfillment == null ? null : fulfillment.getSourceUnitPrice(),
                fulfillment == null ? null : fulfillment.getSourceCurrency(),
                purchase.getOrderStatus(), purchase.getOrderedDate(),
                fulfillment == null ? null : fulfillment.getImageUrl(),
                fulfillment == null ? null : fulfillment.getSourceUrl(),
                fulfillment == null ? null : fulfillment.getTrackingNumber(),
                fulfillment == null ? null : fulfillment.getEstimatedPackedWeightGrams(),
                fulfillment == null ? null : fulfillment.getActualPackedWeightGrams(),
                fulfillment == null ? 0 : fulfillment.getExtraShippingFeeJpy(),
                fulfillment == null ? "NOT_REQUIRED" : fulfillment.getExtraPaymentStatus()
        );
    }

    private void notifyExtraPayment(Purchase purchase, User member, long amount) {
        String title = "[추가 배송비 안내] " + purchase.getProductName();
        String content = "입고 후 실측 결과 예상 중량보다 무거워 추가 배송비 ¥%,d이 발생했습니다. 추가 금액 결제가 확인될 때까지 상품은 발송되지 않습니다."
                .formatted(amount);
        inquiryRepository.save(new Inquiry(0L, member.getMemberId(), title, content, true,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"))));
        try {
            mailSenderService.send("배송 담당자", member.getEmail(), title,
                    "<p>" + HtmlUtils.htmlEscape(content) + "</p>");
        } catch (Exception exception) {
            log.warn("추가 배송비 안내 메일을 보내지 못했습니다. purchaseId={}", purchase.getPurchaseId(), exception);
        }
    }
}
