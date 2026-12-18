package com.zik00.admin.service.agency_management.fulfillment;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.repository.agency_management.warehouse.*;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.domain.Purchase;
import com.zik00.shop.domain.PurchaseFulfillment;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class FulfillmentWorkflowIntegrationTest {
    @Autowired FulfillmentWorkflowService service;
    @Autowired WarehouseAdminOrderRepository orders;
    @Autowired WarehouseReceiptRepository receipts;
    @Autowired InspectionRepository inspections;
    @Autowired ParcelRepository parcels;
    @Autowired AdjustmentRepository adjustments;
    @Autowired AgencyOrderRepository purchases;
    @Autowired PurchaseFulfillmentRepository fulfillments;
    @Autowired ShippingInvoiceService invoices;
    @Autowired jakarta.persistence.EntityManager em;
    @Autowired ReceivingProgressService progress;
    WarehouseOrder order(long member){var order=orders.saveAndFlush(new WarehouseOrder(member,null,"DELIVERY","흐름 테스트"));progress.declare(order.getId(),1,0);return order;}
    WarehouseReceipt arrival(WarehouseOrder order){var r=new WarehouseReceipt("흐름 테스트","TRACK","ORDER","",1,Instant.now().minusSeconds(60),Instant.now());r.match(order.getId());return receipts.saveAndFlush(r);}
    void pass(WarehouseOrder order){var r=arrival(order);service.inspect(r.getId(),new FulfillmentWorkflowService.InspectionInput(r.getVersion(),0,"PASS",1,"상품·옵션·파손·수량 확인"));}
    FulfillmentWorkflowService.ParcelInput packInput(WarehouseOrder... orders){return new FulfillmentWorkflowService.ParcelInput(Arrays.stream(orders).map(WarehouseOrder::getId).toList(),"테스트 수령인 / 일본 배송지 / 연락처","테스트 고객 합배송 요청",true);}
    void zeroInvoice(long order){invoices.publish(new ShippingInvoiceService.Publish(order,1000,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,"EMS",0,0,0,true));}
    @Test void sameMemberConsolidationShipsAllReceiptsAndPersistsTracking(){
        var a=order(900000000321L);var b=order(a.getMemberId());pass(a);pass(b);
        var parcel=service.pack(packInput(a,b));long id=parcel.getId();zeroInvoice(Math.min(a.getId(),b.getId()));
        em.flush();
        assertThat((String)em.createNativeQuery("select destination from fulfillment_parcel where id=:id").setParameter("id",id).getSingleResult()).startsWith("enc:");
        service.parcelAction(id,"ship",new FulfillmentWorkflowService.Action(parcel.getVersion(),"EMS","TEST-TRACK",null,true));em.flush();em.clear();
        var loaded=parcels.findById(id).orElseThrow();assertThat(loaded.getState()).isEqualTo("SHIPPED");assertThat(loaded.getTrackingNumber()).isEqualTo("TEST-TRACK");
        assertThat(loaded.getDestination()).isEqualTo("테스트 수령인 / 일본 배송지 / 연락처");
        assertThat(receipts.findByWarehouseOrderIdIn(List.of(a.getId(),b.getId()))).allMatch(r->r.getDispatchedAt()!=null);
        service.parcelAction(id,"deliver",new FulfillmentWorkflowService.Action(loaded.getVersion(),null,null,"택배사 수령 확인",true));
        assertThat(loaded.getState()).isEqualTo("DELIVERED");
    }
    @Test void otherMembersCannotBeConsolidated(){var a=order(900000000322L);var b=order(900000000323L);pass(a);pass(b);assertThatThrownBy(()->service.pack(packInput(a,b))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("다른 회원");}
    @Test void failedInspectionBlocksPacking(){var o=order(900000000324L);var r=arrival(o);service.inspect(r.getId(),new FulfillmentWorkflowService.InspectionInput(r.getVersion(),0,"HOLD",1,"파손 확인 필요"));assertThatThrownBy(()->service.pack(packInput(o))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("검수");}
    @Test void editedReceiptsRequireReinspection(){var o=order(900000000325L);pass(o);var r=receipts.findByWarehouseOrderIdIn(List.of(o.getId())).getFirst();r.updateDetails("수정 상품","TRACK","ORDER","수정",1);receipts.flush();assertThatThrownBy(()->service.pack(packInput(o))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("재검수");}
    @Test void pendingAdditionalChargeBlocksShippingEvenWhenShippingInvoiceIsSettled(){var o=order(900000000326L);pass(o);var parcel=service.pack(packInput(o));zeroInvoice(o.getId());service.adjustment(new FulfillmentWorkflowService.AdjustmentInput(o.getId(),"CHARGE","PRODUCT_PRICE","JPY",100,"실제 구매 가격 차이",true));assertThatThrownBy(()->service.parcelAction(parcel.getId(),"ship",new FulfillmentWorkflowService.Action(parcel.getVersion(),"EMS","TRACK",null,true))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("추가 결제");}
    @Test void shippingRequiresAnInvoice(){var o=order(900000000327L);pass(o);var p=service.pack(packInput(o));assertThatThrownBy(()->service.parcelAction(p.getId(),"ship",new FulfillmentWorkflowService.Action(p.getVersion(),"EMS","TRACK",null,true))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("배송비");}
    @Test void refundReservesBalanceAndCanBeCompletedOnlyOnce(){
        var purchase=purchases.saveAndFlush(new Purchase(0,900000000328L,"TEST-"+UUID.randomUUID(),"정산 테스트",1,2000,"결제완료",LocalDate.now()));
        fulfillments.saveAndFlush(new PurchaseFulfillment(purchase.getPurchaseId(),null,1000,1000L,null,10000L,"KRW","JPY").withSelectedOptions("{\"색상\":\"화이트\",\"사이즈\":\"M\"}"));
        var order=orders.saveAndFlush(new WarehouseOrder(purchase.getMemberId(),purchase.getPurchaseId(),"PURCHASE",purchase.getProductName()));
        em.flush();em.clear();
        assertThat(service.details(order.getId()).optionsRecorded()).isTrue();
        assertThat(service.details(order.getId()).selectedOptions().get("사이즈")).isEqualTo("M");
        assertThat(service.refundable(order.getId(),"JPY")).isEqualTo(3000);
        var refund=service.adjustment(new FulfillmentWorkflowService.AdjustmentInput(order.getId(),"REFUND","PRODUCT_PRICE","JPY",1000,"차액 환불",true));
        assertThat(service.refundable(order.getId(),"JPY")).isEqualTo(2000);
        service.adjustmentAction(refund.getId(),"complete",new FulfillmentWorkflowService.Action(refund.getVersion(),null,null,"TEST-REFUND-"+UUID.randomUUID(),true));
        assertThat(refund.getState()).isEqualTo("REFUNDED");
        assertThatThrownBy(()->service.adjustmentAction(refund.getId(),"complete",new FulfillmentWorkflowService.Action(refund.getVersion(),null,null,"duplicate",true))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void refundableAmountCannotExceedPaidAmount(){var order=order(900000000329L);assertThatThrownBy(()->service.adjustment(new FulfillmentWorkflowService.AdjustmentInput(order.getId(),"REFUND","OTHER","JPY",1,"지급 내역 없는 환불",true))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("초과");}
    @Test void duplicatePackingIsRejected(){var o=order(900000000330L);pass(o);service.pack(packInput(o));assertThatThrownBy(()->service.pack(packInput(o))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("이미 포장");}
    @Test void consolidatedShippingDeductsEveryOrdersPrepaymentOnce(){
        var selected=new ArrayList<WarehouseOrder>();
        for(int n=0;n<2;n++){
            var purchase=purchases.saveAndFlush(new Purchase(0,900000000331L,"GROUP-"+UUID.randomUUID(),"합배송 차감 테스트",1,2000,"결제완료",LocalDate.now()));
            fulfillments.saveAndFlush(new PurchaseFulfillment(purchase.getPurchaseId(),null,1000,1000L,null,10000L,"KRW","JPY"));
            var order=orders.saveAndFlush(new WarehouseOrder(purchase.getMemberId(),purchase.getPurchaseId(),"PURCHASE",purchase.getProductName()));pass(order);selected.add(order);
        }
        service.pack(packInput(selected.toArray(WarehouseOrder[]::new)));
        long representative=selected.stream().mapToLong(WarehouseOrder::getId).min().orElseThrow();
        var invoice=invoices.publish(new ShippingInvoiceService.Publish(representative,1000,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,"EMS",1500,0,0,true));
        assertThat(invoice.getPrepaidInternationalJpy()).isEqualTo(2000);
        assertThat(invoice.getAmountKrw()).isZero();
        assertThat(invoice.getRefundCreditJpy()).isEqualTo(500);
        assertThat(invoice.settled()).isTrue();
    }

    @Test void repeatedPackingDoesNotCreateAnotherParcel(){
        var order=order(900000000399L);pass(order);service.pack(packInput(order));long before=parcels.count();
        assertThatThrownBy(()->service.pack(packInput(order))).isInstanceOf(IllegalArgumentException.class);
        assertThat(parcels.count()).isEqualTo(before);
    }
    @Test void changedReceiptRejectsAnOlderInspectionWithoutSavingIt(){
        var order=order(900000000398L);var receipt=arrival(order);long old=receipt.getVersion();
        receipt.updateDetails("변경 상품","TRACK","ORDER","변경",1);receipts.flush();
        assertThatThrownBy(()->service.inspect(receipt.getId(),new FulfillmentWorkflowService.InspectionInput(old,0,"PASS",1,"이전 탭에서 검수"))).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThat(inspections.findById(receipt.getId())).isEmpty();
    }
}
