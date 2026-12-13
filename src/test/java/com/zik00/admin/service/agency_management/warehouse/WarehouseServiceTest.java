package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.*;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseReceiptRepository;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.shop.repository.*;
import com.zik00.shop.domain.*;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class WarehouseServiceTest{
 @Test void adminCanEnterBothNumbersBeforeLocalShipping(){
  var order=new WarehouseOrder(1,7L,"PURCHASE","입찰 상품");order.references("","SHOP-ORDER-1");when(orders.findById(5L)).thenReturn(Optional.of(order));
  var purchase=mock(Purchase.class);when(purchase.getOrderStatus()).thenReturn("결제완료");when(purchases.findById(7L)).thenReturn(Optional.of(purchase));
  assertThat(service.trackingEditable(order)).isTrue();
  service.references(5,new References("TRACK-1","SHOP-ORDER-1",0,"CJ"));
  assertThat(order.getLocalTrackingNumber()).isEqualTo("TRACK-1");assertThat(order.getCarrier()).isEqualTo("CJ");
  service.references(5,new References("","SHOP-ORDER-2",0));assertThat(order.getExternalOrderNumber()).isEqualTo("SHOP-ORDER-2");
  when(purchase.getOrderStatus()).thenReturn("낙찰완료");assertThat(service.trackingEditable(order)).isTrue();
  service.references(5,new References("TRACK-1","SHOP-ORDER-2",0));assertThat(order.getLocalTrackingNumber()).isEqualTo("TRACK-1");
  when(purchase.getOrderStatus()).thenReturn("국내 배송중");assertThat(service.trackingEditable(order)).isTrue();
  when(purchase.getOrderStatus()).thenReturn("취소");assertThat(service.trackingEditable(order)).isTrue();
 }
 @Test void deliveryOrderAllowsTrackingWithoutAnAuctionOrPurchase(){
  var order=new WarehouseOrder(1,null,"DELIVERY","배송대행");when(orders.findById(6L)).thenReturn(Optional.of(order));
  assertThat(service.trackingEditable(order)).isTrue();service.references(6,new References("DELIVERY-TRACK","",0));assertThat(order.getLocalTrackingNumber()).isEqualTo("DELIVERY-TRACK");
 }
 final WarehouseOrderRepository orders=mock(WarehouseOrderRepository.class);final WarehouseReceiptRepository receipts=mock(WarehouseReceiptRepository.class);final AgencyOrderRepository purchases=mock(AgencyOrderRepository.class);final PurchaseFulfillmentRepository fulfillments=mock(PurchaseFulfillmentRepository.class);
 final WarehouseService service=new WarehouseService(orders,receipts,purchases,fulfillments,mock(com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository.class));
 @Test void unpaidShippingBlocksWarehouseDispatch(){var o=mock(WarehouseOrder.class);when(o.getPurchaseId()).thenReturn(3L);when(o.getId()).thenReturn(1L);when(orders.findById(1L)).thenReturn(Optional.of(o));var p=mock(Purchase.class);when(p.getOrderStatus()).thenReturn("추가결제대기");when(purchases.findById(3L)).thenReturn(Optional.of(p));var f=mock(PurchaseFulfillment.class);when(f.hasPendingExtraPayment()).thenReturn(true);when(fulfillments.findById(3L)).thenReturn(Optional.of(f));var r=new WarehouseReceipt("상품","","","",1,Instant.now().minusSeconds(100),Instant.now());r.match(1);when(receipts.findById(2L)).thenReturn(Optional.of(r));assertThatThrownBy(()->service.dispatch(2,0)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("추가 배송비");assertThat(r.getDispatchedAt()).isNull();}
 @Test void refusesStaleMatchingVersion(){var r=new WarehouseReceipt("상품","","","",1,Instant.now().minusSeconds(100),Instant.now());when(receipts.findById(2L)).thenReturn(Optional.of(r));assertThatThrownBy(()->service.match(2,new Match(1,9))).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);assertThat(r.getWarehouseOrderId()).isNull();}
 @Test void repeatedImportDoesNotDuplicatePaidOrders(){var p=mock(Purchase.class);when(p.getPurchaseId()).thenReturn(7L);when(p.getOrderStatus()).thenReturn("결제완료");when(purchases.findAllProducts()).thenReturn(List.of(p));var o=mock(WarehouseOrder.class);when(o.getPurchaseId()).thenReturn(7L);when(orders.findAll()).thenReturn(List.of(o));assertThat(service.importPurchases()).isZero();verify(orders,never()).save(any());}

 @Test void registeringOnePaidProductUsesTheExistingWarehouseOrder(){var p=mock(Purchase.class);when(p.getOrderStatus()).thenReturn("결제완료");when(p.getProductName()).thenReturn("신발");when(purchases.findById(7L)).thenReturn(Optional.of(p));var existing=mock(WarehouseOrder.class);when(orders.findByPurchaseId(7L)).thenReturn(Optional.of(existing));assertThat(service.registerPurchase(7)).isSameAs(existing);verify(orders,never()).save(any());}
 @Test void staleReceiptInformationCannotOverwriteANewerEdit(){var receipt=new WarehouseReceipt("미확인 상품","","","",1,Instant.now().minusSeconds(86400),Instant.now());when(receipts.findById(2L)).thenReturn(Optional.of(receipt));assertThatThrownBy(()->service.update(2,new ReceiptDetails("신발","T","O","선반",2,9))).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);assertThat(receipt.getProductName()).isEqualTo("미확인 상품");}
 @Test void packingInvoiceBlocksDispatchEvenWithoutLegacyExtraFee(){var invoice=mock(com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService.class);service.shippingInvoices(invoice);var order=mock(WarehouseOrder.class);when(order.getPurchaseId()).thenReturn(null);when(order.getId()).thenReturn(3L);when(orders.findById(3L)).thenReturn(Optional.of(order));var receipt=new WarehouseReceipt("상품","","","",1,Instant.now(),Instant.now());receipt.match(3);when(receipts.findById(2L)).thenReturn(Optional.of(receipt));doThrow(new IllegalArgumentException("미결제 배송비")).when(invoice).requireSettled(3);assertThatThrownBy(()->service.dispatch(2,0)).hasMessageContaining("미결제");assertThat(receipt.getDispatchedAt()).isNull();}
}
