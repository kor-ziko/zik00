package com.zik00.admin.service.agency_management.fulfillment;

import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.*;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.admin.repository.agency_management.warehouse.*;
import com.zik00.admin.repository.agency_management.shipping.ShippingInvoiceRepository;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.domain.PurchaseFulfillment;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class FulfillmentWorkflowService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private ReceivingProgressService receivingProgress;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private LogisticsGuard logisticsGuard;
    public record InspectionInput(@Min(0)long receiptVersion,@Min(0)long version,@NotBlank String result,@Min(1)int checkedQuantity,@NotBlank @Size(max=2000)String memo) {}
    public record ParcelInput(@NotEmpty @Size(max=50)List<@Positive Long> orderIds,@NotBlank @Size(max=1500)String destination,@NotBlank @Size(max=500)String customerRequest,boolean confirmed) {}
    public record Action(@Min(0)long version,@Size(max=100)String carrier,@Size(max=100)String trackingNumber,@Size(max=200)String evidence,boolean confirmed) {}
    public record PurchaseInput(@Min(0)long version,@NotBlank String stage,@Size(max=2000)String externalOrderNumber,@Size(max=2000)String trackingNumber,@Size(max=30)String carrier,@NotBlank @Size(max=1000)String memo) {}
    public record PurchaseDetail(String productName,int quantity,String sourceUrl,String imageUrl,Map<?,?> selectedOptions,boolean optionsRecorded,String status){}
    public record AdjustmentInput(@Positive long warehouseOrderId,@NotBlank String kind,@NotBlank String reason,@NotBlank String currency,@Min(1) @Max(100000000)long amount,@NotBlank @Size(max=2000)String memo,boolean confirmed) {}
    public record InspectionView(com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt receipt,WarehouseOrder order,Inspection inspection,boolean current) {}
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.admin.service.agency_management.warehouse.WarehouseMatchingService matching;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.mypage.MemberRewardService rewards;
    private final WarehouseAdminOrderRepository orders;
    private final WarehouseReceiptRepository receipts;
    private final AgencyOrderRepository purchases;
    private final PurchaseFulfillmentRepository fulfillments;
    private final ShippingInvoiceRepository invoices;
    private final InspectionRepository inspections;
    private final ParcelRepository parcels;
    private final AdjustmentRepository adjustments;
    private final FulfillmentEventRepository events;
    public FulfillmentWorkflowService(WarehouseAdminOrderRepository orders,WarehouseReceiptRepository receipts,AgencyOrderRepository purchases,
        PurchaseFulfillmentRepository fulfillments,ShippingInvoiceRepository invoices,InspectionRepository inspections,
        ParcelRepository parcels,AdjustmentRepository adjustments,FulfillmentEventRepository events) {
        this.orders=orders;this.receipts=receipts;this.purchases=purchases;this.fulfillments=fulfillments;this.invoices=invoices;
        this.inspections=inspections;this.parcels=parcels;this.adjustments=adjustments;this.events=events;
    }
    public List<InspectionView> inspectionList() {
        return receipts.findAll().stream().sorted(Comparator.comparing(com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt::getId).reversed()).limit(500).map(r->{
            var inspection=inspections.findById(r.getId()).orElse(null);
            return new InspectionView(r,r.getWarehouseOrderId()==null?null:orders.findById(r.getWarehouseOrderId()).orElse(null),inspection,inspection!=null&&inspection.getReceiptVersion()==r.getVersion());
        }).toList();
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Inspection inspect(long receiptId,InspectionInput input) {
        var receipt=receipts.findById(receiptId).orElseThrow(()->bad("입고 기록이 없습니다."));
        if(receipt.getWarehouseOrderId()==null||receipt.getDispatchedAt()!=null)throw bad("주문서가 연결된 보관 중 물품만 검수할 수 있습니다.");
        locked(receipt.getWarehouseOrderId());free(receipt.getWarehouseOrderId());version(receipt.getVersion(),input.receiptVersion());
        if(!Set.of("PASS","HOLD","FAIL").contains(input.result())||input.checkedQuantity()!=receipt.getQuantity())throw bad("입고 수량 전체를 검수하고 합격·보류·불합격을 선택해 주세요.");
        var inspection=inspections.findById(receiptId).orElseGet(()->new Inspection(receiptId));version(inspection.getVersion(),input.version());
        inspection.record(receipt.getVersion(),input.checkedQuantity(),input.result(),input.memo().strip(),actor());inspections.saveAndFlush(inspection);
        var order=orders.findById(receipt.getWarehouseOrderId()).orElseThrow();
        if(order.getPurchaseId()!=null)purchases.findById(order.getPurchaseId()).ifPresent(p->{
            if(!"PASS".equals(input.result()))p.changeOrderStatus("검수보류");
            else {try{requireInspected(order.getId());p.changeOrderStatus("검수완료");}catch(IllegalArgumentException pending){p.changeOrderStatus(receivingProgress==null?"국내 입고완료":receivingProgress.receivingStatus(order));}}
        });
        event(order.getId(),"INSPECTION",input.result()+" / 입고 #"+receiptId+" / "+input.memo());return inspection;
    }
    public void requireInspected(long orderId) {
        if(logisticsGuard!=null)logisticsGuard.requireClear(orderId);
        if(receivingProgress!=null)receivingProgress.requireComplete(orderId);
        var order=orders.findById(orderId).orElseThrow(()->bad("주문서가 없습니다."));active(order);
        var arrivals=receipts.findByWarehouseOrderIdIn(List.of(orderId));
        if(arrivals.isEmpty())throw bad("매칭된 입고품이 없습니다.");
        int quantity=0;
        for(var receipt:arrivals){
            if(receipt.getDispatchedAt()!=null)throw bad("이미 출고된 입고품입니다.");
            var inspection=inspections.findById(receipt.getId()).orElseThrow(()->bad("검수하지 않은 입고품이 있습니다."));
            if(!"PASS".equals(inspection.getResult())||inspection.getReceiptVersion()!=receipt.getVersion()||inspection.getCheckedQuantity()!=receipt.getQuantity())throw bad("검수 보류·불합격 또는 수정 후 재검수가 필요한 입고품이 있습니다.");
            quantity=Math.addExact(quantity,receipt.getQuantity());
        }
        if(order.getPurchaseId()!=null&&quantity!=purchases.findById(order.getPurchaseId()).orElseThrow().getQuantity())throw bad("주문 수량과 입고·검수 수량이 일치해야 합니다.");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public WarehouseOrder purchase(long orderId,PurchaseInput input) {
        var order=locked(orderId);free(orderId);active(order);version(order.getVersion(),input.version());
        if(order.getPurchaseId()==null)throw bad("결제된 구매대행 주문을 선택해 주세요.");
        var purchase=purchases.findById(order.getPurchaseId()).orElseThrow();
        if(!Set.of("결제완료","테스트 결제완료","상품 주문중","구매완료","구매보류","낙찰완료","국내 배송중","주문완료").contains(purchase.getOrderStatus()))throw bad("입고 이후에는 구매 단계를 변경할 수 없습니다.");
        String status=switch(input.stage()){case "PURCHASING"->"상품 주문중";case "PURCHASED"->"구매완료";case "LOCAL_SHIPPING"->"국내 배송중";case "HOLD"->"구매보류";default->throw bad("구매 단계를 확인해 주세요.");};
        if(Set.of("PURCHASED","LOCAL_SHIPPING").contains(input.stage())&&(input.externalOrderNumber()==null||input.externalOrderNumber().isBlank()))throw bad("판매처 오더넘버를 입력해 주세요.");
        if("LOCAL_SHIPPING".equals(input.stage())&&(input.trackingNumber()==null||input.trackingNumber().isBlank()||input.carrier()==null||input.carrier().isBlank()))throw bad("한국 현지 택배사와 트래킹넘버를 입력해 주세요.");
        order.references(input.trackingNumber(),input.externalOrderNumber(),input.carrier());purchase.changeOrderStatus(status);
        event(orderId,"PURCHASE",status+" / "+input.memo());if(matching!=null)matching.referencesChanged(order);return order;
    }
    public List<Parcel> parcels(){return parcels.findTop200ByOrderByIdDesc();}
    public List<Adjustment> adjustments(){return adjustments.findTop200ByOrderByIdDesc();}
    public List<Event> events(long orderId){return events.findTop100ByWarehouseOrderIdOrderByIdDesc(orderId);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void warehouseNote(long orderId,String action,String detail){locked(orderId);event(orderId,action,detail);}
    public PurchaseDetail details(long orderId){var order=orders.findById(orderId).orElseThrow(()->bad("주문서가 없습니다."));if(order.getPurchaseId()==null)return new PurchaseDetail(order.getProductName(),0,null,null,Map.of(),false,"별도 배송 신청");var p=purchases.findById(order.getPurchaseId()).orElseThrow();var f=fulfillments.findById(order.getPurchaseId()).orElse(null);return new PurchaseDetail(p.getProductName(),p.getQuantity(),f==null?null:f.getSourceUrl(),f==null?null:f.getImageUrl(),f==null||f.getSelectedOptionsJson()==null?Map.of():new tools.jackson.databind.ObjectMapper().readValue(f.getSelectedOptionsJson(),Map.class),f!=null&&f.getSelectedOptionsJson()!=null,p.getOrderStatus());}
    public List<Parcel> memberParcels(long memberId){return parcels.findTop100ByMemberIdOrderByIdDesc(memberId);}
    public List<Adjustment> memberAdjustments(long memberId){return adjustments.findTop100ByMemberIdOrderByIdDesc(memberId);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void received(long orderId,long receiptId){var order=locked(orderId);active(order);if(logisticsGuard!=null)logisticsGuard.requireClear(orderId);String state=receivingProgress==null?"COMPLETE":receivingProgress.progress(order).state();status(orderId,switch(state){case "PARTIAL"->"국내 부분입고";case "EXCESS","UNKNOWN"->"입고 수량확인";default->"국내 입고완료";});event(orderId,"RECEIVE","한국 창고 입고 #"+receiptId);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Parcel pack(ParcelInput input) {
        if(!input.confirmed())throw bad("고객의 단독·합배송 요청과 배송지를 확인해 주세요.");
        var ids=input.orderIds().stream().distinct().sorted().toList();
        if(ids.size()!=input.orderIds().size())throw bad("중복 주문서는 묶을 수 없습니다.");
        long member=-1;
        for(long id:ids){var order=locked(id);if(member!=-1&&member!=order.getMemberId())throw bad("다른 회원의 물품은 합배송할 수 없습니다.");member=order.getMemberId();free(id);requireInspected(id);if(invoices.findByWarehouseOrderId(id).isPresent())throw bad("이미 배송비를 확정한 주문은 새로 묶을 수 없습니다.");}
        var parcel=parcels.saveAndFlush(new Parcel(member,ids,input.destination().strip(),input.customerRequest().strip()));
        for(long id:ids){status(id,"포장중");event(id,"PACK","포장 #"+parcel.getId()+" / 고객 요청: "+input.customerRequest());}return parcel;
    }
    public long invoiceOrderId(long orderId){return parcels.forOrder(orderId).map(p->p.getOrderIds().stream().min(Long::compare).orElseThrow()).orElse(orderId);}
    public List<Long> relatedOrders(long orderId){return parcels.forOrder(orderId).map(p->p.getOrderIds().stream().sorted().toList()).orElse(List.of(orderId));}
    public void requireInvoiceAllowed(long orderId){
        locked(orderId);
        var parcel=parcels.forOrder(orderId).orElseThrow(()->bad("검수 완료 후 단독·합배송 포장을 먼저 등록해 주세요."));
        if(!"PACKING".equals(parcel.getState()))throw bad("출고 전 포장 건만 실측 운임을 확정할 수 있습니다.");
        if(invoiceOrderId(orderId)!=orderId)throw bad("합배송 대표 주문서 #"+invoiceOrderId(orderId)+"에서 한 번만 배송비를 확정해 주세요.");
        for(long id:parcel.getOrderIds())requireInspected(id);
    }
    public void requireReceiptEditable(long orderId){locked(orderId);free(orderId);}
    public void rejectLegacyDispatch(){throw bad("배송 관리에서 검수·포장·정산을 확인한 뒤 묶음 전체를 출고해 주세요.");}
    public void requireSettled(long orderId){
        var ids=relatedOrders(orderId);
        if(adjustments.findByWarehouseOrderIdIn(ids).stream().anyMatch(a->"CHARGE".equals(a.getKind())&&Set.of("PENDING","PAYMENT_PENDING").contains(a.getState())))throw bad("추가 결제 대기 건을 정산한 후 출고해 주세요.");
        if(!invoices.findByWarehouseOrderId(invoiceOrderId(orderId)).map(com.zik00.admin.domain.agency_management.shipping.ShippingInvoice::settled).orElse(false))throw bad("포장 실측 배송비 확정과 PG 결제를 확인해 주세요.");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Parcel parcelAction(long id,String action,Action input){
        var parcel=parcels.findById(id).orElseThrow(()->bad("포장 건이 없습니다."));
        var ids=parcel.getOrderIds().stream().sorted().toList();for(long orderId:ids)locked(orderId);
        version(parcel.getVersion(),input.version());if(!input.confirmed())throw bad("실제 처리 내용을 확인해 주세요.");
        switch(action){
            case "ship"->{
                if(!"PACKING".equals(parcel.getState()))throw bad("포장 중인 건만 출고할 수 있습니다.");
                if(input.carrier()==null||input.carrier().isBlank()||input.trackingNumber()==null||input.trackingNumber().isBlank()||input.trackingNumber().chars().anyMatch(Character::isISOControl))throw bad("국제배송 택배사와 운송장 번호를 입력해 주세요.");
                for(long orderId:ids){requireInspected(orderId);requireSettled(orderId);}
                if(logisticsGuard!=null)logisticsGuard.claimTracking(id,input.trackingNumber());
                for(var receipt:receipts.findByWarehouseOrderIdIn(ids))receipt.dispatch(Instant.now());
                parcel.ship(input.carrier().strip(),input.trackingNumber().strip());
                for(long orderId:ids){var order=orders.findById(orderId).orElseThrow();if(order.getPurchaseId()!=null){var fulfillment=fulfillments.findById(order.getPurchaseId()).orElseGet(()->new PurchaseFulfillment(order.getPurchaseId(),null));fulfillment.changeTrackingNumber(parcel.getTrackingNumber());fulfillments.save(fulfillment);}status(orderId,"국제 배송중");event(orderId,"SHIP","포장 #"+id+" / "+parcel.getCarrier()+" / "+parcel.getTrackingNumber());}
            }
            case "deliver"->{if(!"SHIPPED".equals(parcel.getState()))throw bad("국제배송 중인 건만 수령 완료할 수 있습니다.");if(input.evidence()==null||input.evidence().isBlank())throw bad("배송 완료 확인 근거를 입력해 주세요.");parcel.deliver();for(long orderId:ids){status(orderId,"배송완료");event(orderId,"DELIVER",input.evidence());}if(rewards!=null)rewards.reconcile(parcel.getMemberId());}
            case "cancel"->{if(!"PACKING".equals(parcel.getState()))throw bad("출고 전 포장만 해제할 수 있습니다.");if(invoices.findByWarehouseOrderId(invoiceOrderId(ids.getFirst())).isPresent())throw bad("배송비가 확정된 포장은 해제할 수 없습니다. 정산 기록을 먼저 확인해 주세요.");for(long orderId:ids){status(orderId,"검수완료");event(orderId,"UNPACK","포장 #"+id+" 해제");}parcel.cancel();}
            default->throw bad("지원하지 않는 포장 작업입니다.");
        }
        return parcels.saveAndFlush(parcel);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Adjustment adjustment(AdjustmentInput input){
        var order=locked(input.warehouseOrderId());
        if(input.amount()<1||input.amount()>100000000)throw bad("정산 금액 범위를 확인해 주세요.");
        if(!input.confirmed()||!Set.of("CHARGE","REFUND").contains(input.kind())||!Set.of("KRW","JPY").contains(input.currency())||!Set.of("PRODUCT_PRICE","OUT_OF_STOCK","SHIPPING_DIFFERENCE","RETURN","OTHER").contains(input.reason()))throw bad("정산 유형·통화·사유와 금액을 확인해 주세요.");
        if("CHARGE".equals(input.kind())){active(order);if(parcels.forOrder(order.getId()).filter(p->!"PACKING".equals(p.getState())).isPresent())throw bad("출고 이후 추가 청구는 등록할 수 없습니다.");}
        if("CHARGE".equals(input.kind())&&Set.of("SHIPPING_DIFFERENCE","OUT_OF_STOCK").contains(input.reason()))throw bad("배송비 차액은 실측 배송비 청구로 처리하고, 품절 건은 환불로 등록해 주세요.");
        if("REFUND".equals(input.kind())&&input.amount()>refundable(order.getId(),input.currency()))throw bad("기결제·기환불 내역 기준 환불 가능 금액을 초과합니다.");
        if("OUT_OF_STOCK".equals(input.reason())){free(order.getId());if(order.getPurchaseId()==null)throw bad("품절 취소할 구매 주문이 없습니다.");var p=purchases.findById(order.getPurchaseId()).orElseThrow();if(Set.of("국제 배송중","배송완료").contains(p.getOrderStatus()))throw bad("출고한 상품은 반품 절차로 정산해 주세요.");if(input.amount()!=refundable(order.getId(),input.currency()))throw bad("품절 취소는 해당 주문·통화의 환불 가능액 전체로 등록해 주세요.");p.changeOrderStatus("취소");}
        var adjustment=adjustments.saveAndFlush(new Adjustment(order.getId(),order.getMemberId(),input.kind(),input.reason(),input.currency(),input.amount(),input.memo().strip()));
        event(order.getId(),input.kind(),"정산 #"+adjustment.getId()+" / "+input.currency()+" "+input.amount()+" / "+input.memo());return adjustment;
    }
    public long refundable(long orderId,String currency){
        // A refund belongs to one order. Group shipping credit is assigned to its invoice's representative order.
        var order=orders.findById(orderId).orElseThrow(()->bad("주문서가 없습니다."));long paid=0;
        if(order.getPurchaseId()!=null){var p=purchases.findById(order.getPurchaseId()).orElseThrow();if("테스트 결제완료".equals(p.getOrderStatus()))return 0;var f=fulfillments.findById(order.getPurchaseId()).orElse(null);if(f!=null&&currency.equals(f.getPaymentCurrency())){paid=p.getPaymentAmount();if("JPY".equals(currency)&&f.getChargedShippingFeeJpy()!=null)paid=Math.addExact(paid,f.getChargedShippingFeeJpy());}}
        var invoice=invoices.findByWarehouseOrderId(orderId).orElse(null);if(invoice!=null&&"KRW".equals(currency)&&"PAID".equals(invoice.getState()))paid=Math.addExact(paid,invoice.getAmountKrw());
        long reserved=0;for(var a:adjustments.findByWarehouseOrderIdIn(List.of(orderId))){if(!currency.equals(a.getCurrency())||"CANCELED".equals(a.getState()))continue;if("REFUND".equals(a.getKind()))reserved=Math.addExact(reserved,a.getAmount());else if("PAID".equals(a.getState()))paid=Math.addExact(paid,a.getAmount());}
        return Math.max(0,paid-reserved);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Adjustment adjustmentAction(long id,String action,Action input){
        var adjustment=adjustments.findById(id).orElseThrow(()->bad("정산 건이 없습니다."));locked(adjustment.getWarehouseOrderId());version(adjustment.getVersion(),input.version());
        if(!"PENDING".equals(adjustment.getState())||!input.confirmed())throw bad("대기 중인 정산과 실제 처리 내역을 확인해 주세요.");
        if("cancel".equals(action)){if(input.evidence()==null||input.evidence().isBlank())throw bad("취소 사유를 입력해 주세요.");adjustment.cancel();}
        else if("complete".equals(action)){if(input.evidence()==null||input.evidence().isBlank())throw bad("PG 취소번호·이체 확인번호 등 실제 수납·환불 증빙을 입력해 주세요.");if(adjustments.existsByEvidenceAndStateNot(input.evidence().strip(),"CANCELED"))throw bad("이미 사용한 정산 증빙입니다. 중복 처리할 수 없습니다.");adjustment.complete(input.evidence().strip(),actor());}
        else throw bad("정산 작업을 확인해 주세요.");
        if(rewards!=null&&"REFUND".equals(adjustment.getKind())&&"REFUNDED".equals(adjustment.getState()))rewards.reconcile(adjustment.getMemberId());
        event(adjustment.getWarehouseOrderId(),"SETTLEMENT_"+action.toUpperCase(Locale.ROOT),"정산 #"+id+" / 증빙: "+input.evidence());return adjustments.saveAndFlush(adjustment);
    }
    private void status(long id,String status){var order=orders.findById(id).orElseThrow();if(order.getPurchaseId()!=null)purchases.findById(order.getPurchaseId()).ifPresent(p->p.changeOrderStatus(status));}
    private WarehouseOrder locked(long id){return orders.locked(id).orElseThrow(()->bad("주문서가 없습니다."));}
    private void free(long id){if(parcels.forOrder(id).isPresent())throw bad("이미 포장 묶음에 포함된 주문입니다. 포장 해제 후 변경해 주세요.");}
    private void active(WarehouseOrder order){if(order.getPurchaseId()!=null){var p=purchases.findById(order.getPurchaseId()).orElseThrow(()->bad("연결 주문이 없습니다."));if("테스트 결제완료".equals(p.getOrderStatus()))throw bad("테스트 결제 주문은 실제 구매·출고할 수 없습니다.");if(Set.of("취소","국제 배송중","배송완료").contains(p.getOrderStatus()))throw bad("취소·출고·배송 완료 주문은 변경할 수 없습니다.");}}
    private void version(long actual,long expected){if(actual!=expected)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 작업자가 수정했습니다. 새로 조회해 주세요.");}
    private void event(long order,String action,String detail){events.save(new Event(order,action,detail.length()>2000?detail.substring(0,2000):detail,actor()));}
    private String actor(){var auth=SecurityContextHolder.getContext().getAuthentication();return auth==null?"SYSTEM":auth.getName();}
    private IllegalArgumentException bad(String message){return new IllegalArgumentException(message);}
}
