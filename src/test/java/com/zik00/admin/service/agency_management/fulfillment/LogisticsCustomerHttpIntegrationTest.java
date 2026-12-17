package com.zik00.admin.service.agency_management.fulfillment;

import com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository;
import com.zik00.admin.service.agency_management.warehouse.WarehouseService;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.Arrival;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.UserRepository;
import com.zik00.shop.service.auth.JwtService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.*;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(classes=com.zik00.shop.ShopApplication.class)
@AutoConfigureMockMvc @Transactional
class LogisticsCustomerHttpIntegrationTest {
 @Autowired MockMvc mvc; @Autowired UserRepository users; @Autowired JwtService jwt;
 @Autowired WarehouseAdminOrderRepository orders; @Autowired LogisticsOperationsService operations;
 @Autowired WarehouseService warehouse; @Autowired ObjectMapper mapper;
 @Autowired FulfillmentWorkflowService workflow;
 @Autowired com.zik00.shop.repository.PurchaseRepository purchases;
 @Autowired com.zik00.shop.repository.PurchaseFulfillmentRepository fulfillments;
 @Autowired com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService shippingInvoices;
 @Autowired jakarta.persistence.EntityManager entityManager;
 @org.springframework.test.context.bean.override.mockito.MockitoBean com.zik00.shop.service.integrations.DeliveryTrackingGateway tracking;
 static final String ORIGIN="https://client.zikmarket.com";
 User member(){return users.saveAndFlush(new User("연결 점검",LocalDate.of(1990,1,1),"M","연결 점검","03-0000-0000","logistics-http-"+UUID.randomUUID(),0,0,"090-0000-0000","logistics@example.test",0,LocalDate.now(),"일반회원",false));}
 String token(User user){return jwt.issue(user.getAccessId()).accessToken();}
 @Test void paidKoreanPurchaseReachesJapaneseReceiptAndCustomerSeesEveryWarehouseAndShippingStage()throws Exception{
  var owner=member();String access=token(owner),ref=UUID.randomUUID().toString();
  // Represents a successful PG callback. No payment, seller purchase or carrier request is sent.
  var purchase=purchases.saveAndFlush(new com.zik00.shop.domain.Purchase(0,owner.getMemberId(),"KR-JP-"+ref,"한국 상품",1,3000,"결제완료",LocalDate.now()));
  fulfillments.saveAndFlush(new com.zik00.shop.domain.PurchaseFulfillment(purchase.getPurchaseId(),null,1000,1000L,null,20000L,"KRW","JPY"));
  var order=orders.saveAndFlush(new WarehouseOrder(owner.getMemberId(),purchase.getPurchaseId(),"PURCHASE",purchase.getProductName()));
  workflow.purchase(order.getId(),new FulfillmentWorkflowService.PurchaseInput(order.getVersion(),"PURCHASED","SELLER-"+ref,"","","한국 판매처 수동 구매 확인"));entityManager.flush();
  workflow.purchase(order.getId(),new FulfillmentWorkflowService.PurchaseInput(order.getVersion(),"LOCAL_SHIPPING","SELLER-"+ref,"KR-IN-"+ref,"CJ","판매처에서 한국 창고로 배송"));entityManager.flush();
  var receipt=warehouse.receive(new Arrival(purchase.getProductName(),"KR-IN-"+ref,"SELLER-"+ref,"한국 창고 도착",1,Instant.now().minusSeconds(30),order.getId())).receipt();
  mvc.perform(get("/api/mypage/logistics/orders").header("Origin",ORIGIN).header("Authorization","Bearer "+access)).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].received").value(1)).andExpect(jsonPath("$.items[0].stage").value("AWAITING_INSPECTION"));
  workflow.inspect(receipt.getId(),new FulfillmentWorkflowService.InspectionInput(receipt.getVersion(),0,"PASS",1,"수량·상태·옵션 확인"));
  var parcel=workflow.pack(new FulfillmentWorkflowService.ParcelInput(java.util.List.of(order.getId()),"日本 東京都 テスト配送先","일본 배송 포장 확인",true));
  var invoice=shippingInvoices.publish(new com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService.Publish(order.getId(),1000,java.math.BigDecimal.TEN,java.math.BigDecimal.TEN,java.math.BigDecimal.TEN,"EMS",1000,1200,0,true));
  assertThat(invoice.getAmountKrw()).isEqualTo(1200);
  var ship=new FulfillmentWorkflowService.Action(parcel.getVersion(),"EMS","JP-OUT-"+ref,null,true);
  assertThatThrownBy(()->workflow.parcelAction(parcel.getId(),"ship",ship)).hasMessageContaining("결제");
  mvc.perform(get("/api/mypage/shipping-invoices").header("Origin",ORIGIN).header("Authorization","Bearer "+access)).andExpect(status().isOk()).andExpect(jsonPath("$[0].amountKrw").value(1200)).andExpect(jsonPath("$[0].state").value("PENDING"));
  invoice.startPayment("TEST-ONLY-"+ref);invoice.paymentResult("TEST-ONLY-"+ref,true,false);entityManager.flush();
  workflow.parcelAction(parcel.getId(),"ship",new FulfillmentWorkflowService.Action(parcel.getVersion(),"EMS","JP-OUT-"+ref,null,true));entityManager.flush();
  mvc.perform(get("/api/mypage/fulfillment/tracking/"+purchase.getPurchaseId()).header("Origin",ORIGIN).header("Authorization","Bearer "+access)).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("SHIPPED")).andExpect(jsonPath("$.trackingNumber").value("JP-OUT-"+ref));
  workflow.parcelAction(parcel.getId(),"deliver",new FulfillmentWorkflowService.Action(parcel.getVersion(),null,null,"일본 수령 증빙 확인",true));entityManager.flush();
  mvc.perform(get("/api/mypage/fulfillment/tracking/"+purchase.getPurchaseId()).header("Origin",ORIGIN).header("Authorization","Bearer "+access)).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("DELIVERED")).andExpect(jsonPath("$.deliveredAt").isNotEmpty());
  assertThat(purchases.findById(purchase.getPurchaseId()).orElseThrow().getOrderStatus()).isEqualTo("배송완료");
  mvc.perform(get("/api/mypage/fulfillment/tracking/"+purchase.getPurchaseId()).header("Origin",ORIGIN).header("Authorization","Bearer "+token(member()))).andExpect(status().isNotFound());
 }
 @Test void removedReverseShippingTrackingIsNotExposed()throws Exception{var user=member();mvc.perform(get("/api/mypage/warehouse-orders/1/tracking").header("Origin",ORIGIN).header("Authorization","Bearer "+token(user))).andExpect(status().isNotFound());}
 org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder write(String path,String token,String json)throws Exception{
  var response=mvc.perform(get("/api/auth/csrf").header("Origin",ORIGIN)).andExpect(status().isOk()).andReturn().getResponse();
  var csrf=mapper.readTree(response.getContentAsString());
  return post(path).header("Origin",ORIGIN).header("Authorization","Bearer "+token).cookie(response.getCookies()).header(csrf.path("headerName").asText(),csrf.path("token").asText()).contentType("application/json").content(json);
 }
 @Test void customerQuantityAndCaseChangesReachAdminAndReturnToTheCorrectCustomer()throws Exception{
  var owner=member();var other=member();String token=token(owner),otherToken=token(other);
  var own=orders.saveAndFlush(new WarehouseOrder(owner.getMemberId(),null,"DELIVERY","고객 연결 점검 "+UUID.randomUUID()));
  var foreign=orders.saveAndFlush(new WarehouseOrder(other.getMemberId(),null,"DELIVERY","다른 회원 비공개 상품"));
  mvc.perform(get("/api/mypage/logistics/orders").header("Origin",ORIGIN).header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].id").value(own.getId()));
  mvc.perform(write("/api/mypage/logistics/orders/"+own.getId()+"/expected",token,"{\"quantity\":3,\"version\":0}")).andExpect(status().isNoContent());
  assertThat(operations.board(own.getProductName(),"ALL",false,0,50,null).items().getFirst().expected()).isEqualTo(3);
  mvc.perform(write("/api/mypage/logistics/orders/"+foreign.getId()+"/expected",token,"{\"quantity\":99,\"version\":0}")).andExpect(status().isNotFound());
  var result=mvc.perform(write("/api/mypage/logistics/cases",token,"{\"orderId\":"+own.getId()+",\"kind\":\"INCIDENT\",\"message\":\"입고 누락 확인 요청\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("REQUESTED")).andReturn();
  long id=mapper.readTree(result.getResponse().getContentAsString()).path("id").asLong();
  var adminCase=operations.cases(null).stream().filter(c->c.id()==id).findFirst().orElseThrow();
  assertThat(adminCase.request()).isEqualTo("입고 누락 확인 요청");
  operations.transition(id,"approve",new LogisticsOperationsService.CaseAction(adminCase.version(),"창고 확인을 진행합니다",null,null,false,null,true),null);
  mvc.perform(get("/api/mypage/logistics/cases").header("Origin",ORIGIN).header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].state").value("APPROVED")).andExpect(jsonPath("$[0].note").value("창고 확인을 진행합니다"));
  mvc.perform(get("/api/mypage/logistics/cases/"+id+"/events").header("Origin",ORIGIN).header("Authorization","Bearer "+otherToken)).andExpect(status().isNotFound());
  mvc.perform(write("/api/mypage/logistics/cases/"+id+"/cancel",token,"{\"version\":1,\"note\":\"취소 시도\",\"confirmed\":true}")).andExpect(status().isBadRequest());
 }
 @Test void adminEvidenceIsVisibleOnlyThroughTheOwnersAuthenticatedImageRoutes()throws Exception{
  var owner=member();var other=member();String token=token(owner);
  var order=orders.saveAndFlush(new WarehouseOrder(owner.getMemberId(),null,"DELIVERY","사진 연결 점검"));
  operations.declare(order.getId(),1,0,null);
  var receipt=warehouse.receive(new Arrival(order.getProductName(),"HTTP-"+UUID.randomUUID(),"","",1,Instant.now().minusSeconds(30),order.getId())).receipt();
  var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(12,12,BufferedImage.TYPE_INT_RGB),"png",bytes);
  var photo=operations.photo(receipt.getId(),receipt.getVersion(),"입고 상태 증빙",bytes.toByteArray());
  mvc.perform(get("/api/mypage/logistics/orders/"+order.getId()+"/photos").header("Origin",ORIGIN).header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].photos[0].id").value(photo.id())).andExpect(jsonPath("$[0].photos[0].caption").value("입고 상태 증빙"));
  mvc.perform(get("/api/mypage/logistics/photos/"+photo.id()).header("Origin",ORIGIN).header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg")).andExpect(header().string("Cache-Control","no-store"));
  mvc.perform(get("/api/mypage/logistics/photos/"+photo.id()).header("Origin",ORIGIN).header("Authorization","Bearer "+token(other))).andExpect(status().isNotFound());
  mvc.perform(get("/api/mypage/logistics/photos/"+photo.id()).header("Origin",ORIGIN)).andExpect(status().isUnauthorized());
 }
}
