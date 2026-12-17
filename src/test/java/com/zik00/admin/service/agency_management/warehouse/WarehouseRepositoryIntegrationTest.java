package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.shop.repository.WarehouseOrderRepository;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseReceiptRepository;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class WarehouseRepositoryIntegrationTest{
 @Autowired jakarta.persistence.EntityManager entityManager;
 @Test void bothNumbersAndTheCarrierSurviveReload(){
  var order=new WarehouseOrder(900000000091L,null,"PURCHASE","배송 정보 저장 테스트");
  order.references("TRACK-91 00","ORDER-91 00","CJ");orders.saveAndFlush(order);long id=order.getId();entityManager.clear();
  var reloaded=orders.findById(id).orElseThrow();
  assertThat(reloaded.getCarrier()).isEqualTo("CJ");assertThat(reloaded.getLocalTrackingNumber()).isEqualTo("TRACK-91 00");assertThat(reloaded.getExternalOrderNumber()).isEqualTo("ORDER-91 00");
  assertThat(adminOrders.search("TRACK9100","TRACK9100","PURCHASE",null,null,PageRequest.of(0,100))).extracting(v->v.order().getId()).containsExactly(id);
 }
 @Autowired WarehouseOrderRepository orders;
 @Autowired WarehouseReceiptRepository receipts;
 @Test void searchesNormalizedReferencesAndRestrictsStorageToItsOwner(){
  var delivery=new WarehouseOrder(900000000001L,null,"DELIVERY","창고 회귀테스트");delivery.references("QA-91 23",null);orders.saveAndFlush(delivery);
  var purchase=new WarehouseOrder(900000000002L,null,"PURCHASE","창고 회귀테스트");purchase.references(null,"QA-91 23");orders.saveAndFlush(purchase);
  assertThat(orders.search("QA9123",WarehouseOrder.key("QA9123"),"DELIVERY",PageRequest.of(0,100))).extracting(v->v.order().getId()).contains(delivery.getId()).doesNotContain(purchase.getId());
  assertThat(orders.search("QA9123",WarehouseOrder.key("QA9123"),"PURCHASE",PageRequest.of(0,100))).extracting(v->v.order().getId()).contains(purchase.getId()).doesNotContain(delivery.getId());
  var r=new WarehouseReceipt("창고 회귀테스트","QA-91 23","","",1,Instant.now().minusSeconds(86400),Instant.now());receipts.saveAndFlush(r);
  assertThat(orders.storage(delivery.getMemberId(),PageRequest.of(0,200))).isEmpty();
  r.match(delivery.getId());receipts.flush();
  assertThat(orders.storage(delivery.getMemberId(),PageRequest.of(0,200))).extracting(v->v.id()).contains(r.getId());
  assertThat(orders.storage(purchase.getMemberId(),PageRequest.of(0,200))).isEmpty();
  assertThat(receipts.search("창고 회귀테스트","MATCHED",PageRequest.of(0,200))).extracting(WarehouseReceipt::getId).contains(r.getId());
 }

 @Autowired com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository adminOrders;
 @Autowired WarehouseService warehouseService;
 @Test void standaloneOrderCanBeFoundByItsAssignedOrderNumber(){var order=new WarehouseOrder(900000000071L,null,"DELIVERY","자동 부여 번호 테스트");order.references("SHIP-2026","");orders.saveAndFlush(order);assertThat(warehouseService.orders("WH-"+order.getId(),"ALL")).extracting(v->v.order().getId()).containsExactly(order.getId());}
 @Test void bothOrderNumbersAndTrackingNumbersAreSearchableForBothServiceTypes(){
  var delivery=new WarehouseOrder(900000000051L,null,"DELIVERY","유형별 번호 검색 테스트");delivery.references("TRACK-55 20","ORDER-66 30");orders.saveAndFlush(delivery);
  var purchase=new WarehouseOrder(900000000052L,null,"PURCHASE","유형별 번호 검색 테스트");purchase.references("TRACK-55 21","ORDER-66 31");orders.saveAndFlush(purchase);
  assertThat(warehouseService.orders("track552","ALL")).extracting(v->v.order().getId()).contains(delivery.getId(),purchase.getId());
  assertThat(warehouseService.orders("order663","ALL")).extracting(v->v.order().getId()).contains(delivery.getId(),purchase.getId());
  assertThat(warehouseService.orders("track5521","PURCHASE")).extracting(v->v.order().getId()).containsExactly(purchase.getId());
  assertThat(warehouseService.orders("order6630","DELIVERY")).extracting(v->v.order().getId()).containsExactly(delivery.getId());
 }
 @Test void matchingBothServiceTypesUsesActualCompletionAndPreservesNoDataRegistration(){
  for(String type:java.util.List.of("DELIVERY","PURCHASE")){
   String number="FLOW-"+type+"-79 30";Instant arrived=Instant.now().minusSeconds(4*86400);
   var received=warehouseService.receive(new com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.Arrival("미확인 상품",type.equals("DELIVERY")?number:"",type.equals("PURCHASE")?number:"","확인 대기",1,arrived,null));
   assertThat(received.state()).isEqualTo("NO_DATA");assertThat(received.storageDays()).isZero();Instant registered=received.receipt().getNoDataRegisteredAt();
   var order=new WarehouseOrder(900000000053L,null,type,"매칭 흐름 테스트");order.references(type.equals("DELIVERY")?number:"",type.equals("PURCHASE")?number:"");orders.saveAndFlush(order);
   var matched=warehouseService.match(received.receipt().getId(),new com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.Match(order.getId(),received.receipt().getVersion()));
   assertThat(matched.state()).isEqualTo("MATCHED");assertThat(matched.receipt().getReceivedAt()).isEqualTo(arrived);assertThat(matched.receipt().getNoDataRegisteredAt()).isEqualTo(registered);assertThat(matched.storageDays()).isZero();assertThat(matched.receipt().getReceivingCompletedAt()).isAfterOrEqualTo(registered);
  }
 }
 @Test void integratedPaidOrderSearchUsesNormalizedReferencesAndExcludesUnlinkedParcels(){
  var first=new WarehouseOrder(900000000031L,900000000041L,"PURCHASE","통합 검색 회귀테스트");first.references("","SEARCH-44 11");orders.saveAndFlush(first);
  var second=new WarehouseOrder(900000000032L,900000000042L,"PURCHASE","통합 검색 회귀테스트");second.references("","SEARCH-44 12");orders.saveAndFlush(second);
  var delivery=new WarehouseOrder(900000000033L,null,"DELIVERY","통합 검색 회귀테스트");delivery.references("SEARCH-44 11","");orders.saveAndFlush(delivery);
  assertThat(warehouseService.matchingPurchaseIds("search4411")).containsExactly(first.getPurchaseId());
 }
 @Test void adminLookupScopesMemberBeforeLimitingAndCanScopeOnePaidProduct(){
  long member=900000000011L;var target=new WarehouseOrder(member,900000000021L,"PURCHASE","회원 범위 회귀테스트");target.references("", "SCOPE-001");orders.saveAndFlush(target);
  var other=new WarehouseOrder(900000000012L,900000000022L,"PURCHASE","회원 범위 회귀테스트");other.references("", "SCOPE-002");orders.saveAndFlush(other);
  assertThat(adminOrders.search("SCOPE001","SCOPE001","PURCHASE",member,null,PageRequest.of(0,1))).extracting(v->v.order().getId()).containsExactly(target.getId());
  assertThat(adminOrders.search("","","ALL",member,900000000021L,PageRequest.of(0,100))).extracting(v->v.order().getId()).containsExactly(target.getId());
  assertThat(adminOrders.search("","","ALL",member,900000000022L,PageRequest.of(0,100))).isEmpty();
 }
}
