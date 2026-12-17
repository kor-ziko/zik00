package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.*;
import com.zik00.shop.repository.WarehouseOrderRepository;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseReceiptRepository;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class WarehouseShippingRequirementsTest {
 @Autowired WarehouseOrderRepository orders;
 @Autowired WarehouseReceiptRepository receipts;
 @Autowired WarehouseService service;
 @Autowired WarehouseMatchingService matching;
 @Autowired jakarta.persistence.EntityManager em;
 @Autowired tools.jackson.databind.ObjectMapper mapper;
 @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Test void retiredWaybillColumnsAreAbsentAndHistoricalArchiveRemainsAvailable(){assertThat(jdbc.queryForObject("select count(*) from information_schema.columns where table_schema=database() and table_name='warehouse_order' and column_name in ('domestic_waybill','domestic_waybill_key','domestic_carrier','domestic_waybill_issued_at')",Integer.class)).isZero();assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_schema=database() and table_name='warehouse_retired_domestic_waybill'",Integer.class)).isEqualTo(1);}
 String key(){return "REQ"+UUID.randomUUID().toString().replace("-","");}
 @Test void internalMatchingKeysAreExcludedFromJson(){var o=new WarehouseOrder(1,null,"DELIVERY","응답 검사");o.references("PRIVATE-T","PRIVATE-O");String json=mapper.writeValueAsString(o);assertThat(json).doesNotContain("referenceKeys","domesticWaybill","domesticCarrier").contains("localTrackingNumbers");}
 @Test void secondTrackingAndMerchantNumbersSurviveReloadAndAutomaticallyMatch(){
  String k=key();var o=new WarehouseOrder(900000000681L,null,"DELIVERY","복수번호");o.references(k+"T1\n"+k+"T2",k+"O1\n"+k+"O2","CJ");orders.saveAndFlush(o);long id=o.getId();em.clear();
  var reloaded=orders.findById(id).orElseThrow();assertThat(reloaded.getLocalTrackingNumbers()).hasSize(2);assertThat(reloaded.getExternalOrderNumbers()).hasSize(2);
  assertThat(service.orders(k+"T2","ALL")).extracting(v->v.order().getId()).containsExactly(id);
  var result=service.receive(new Arrival("자동매칭",k+"T2",k+"O2","",1,Instant.now().minusSeconds(60),null));assertThat(result.state()).isEqualTo("MATCHED");assertThat(result.order().getId()).isEqualTo(id);
  assertThat(orders.storage(reloaded.getMemberId(),PageRequest.of(0,200))).extracting(v->v.id()).contains(result.receipt().getId());
 }
 @Test void normalizedDuplicateTrackingIsRejectedAcrossDifferentOrders(){
  String k=key();var a=new WarehouseOrder(900000000682L,null,"DELIVERY","중복방지");a.references(k+"-100","");orders.saveAndFlush(a);
  var b=new WarehouseOrder(900000000683L,null,"DELIVERY","중복방지");b.references(k+"100","");assertThatThrownBy(()->orders.saveAndFlush(b)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
 }
 @Test void conflictingNumbersNeverAutomaticallyConnectDifferentOwners(){
  String k=key();var a=new WarehouseOrder(900000000684L,null,"DELIVERY","회원A");a.references(k+"T","");orders.saveAndFlush(a);var b=new WarehouseOrder(900000000685L,null,"PURCHASE","회원B");b.references("",k+"O");orders.saveAndFlush(b);
  var result=service.receive(new Arrival("불일치",k+"T",k+"O","",1,Instant.now().minusSeconds(3600),null));assertThat(result.state()).isEqualTo("NO_DATA");assertThat(result.storageDays()).isZero();
 }
 @Test void laterNumberRegistrationReleasesNoDataAndStartsCompletionClock(){
  String k=key();Instant arrival=Instant.now().minusSeconds(5*86400);var r=service.receive(new Arrival("노데이터",k+"T","","",1,arrival,null));Instant registered=r.receipt().getNoDataRegisteredAt();
  var o=orders.saveAndFlush(new WarehouseOrder(900000000686L,null,"DELIVERY","나중에 번호 등록"));service.references(o.getId(),new References(k+"T","",o.getVersion(),"CJ"));em.flush();em.clear();var loaded=receipts.findById(r.receipt().getId()).orElseThrow();
  assertThat(loaded.getWarehouseOrderId()).isEqualTo(o.getId());assertThat(loaded.getNoDataRegisteredAt()).isBetween(registered.minusNanos(1000),registered.plusNanos(1000));assertThat(loaded.getReceivingCompletedAt()).isAfterOrEqualTo(registered.minusNanos(1000));assertThat(loaded.storageDays(Instant.now())).isZero();
 }


 @Test void datesRecalculateEachClockAndDispatchedCargoCannotChange(){
  var now=Instant.parse("2026-12-15T03:00:00Z");var r=new WarehouseReceipt("날짜","","","",1,now.minusSeconds(10*86400),now.minusSeconds(5*86400));assertThat(r.storageDays(now)).isEqualTo(5);
  r.completeReceiving(1,now.minusSeconds(2*86400));assertThat(r.storageDays(now)).isEqualTo(2);assertThat(r.getStorageBaseType()).isEqualTo("RECEIVING_COMPLETED");
  r.dates(now.minusSeconds(86400),r.getNoDataRegisteredAt(),now);assertThat(r.storageDays(now)).isEqualTo(1);r.dispatch(now);assertThat(r.storageDays(now.plusSeconds(86400))).isEqualTo(1);assertThatThrownBy(()->r.dates(now,now,now)).isInstanceOf(IllegalArgumentException.class);
 }
}
