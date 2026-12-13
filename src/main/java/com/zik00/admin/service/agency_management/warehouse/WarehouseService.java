package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.*;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseReceiptRepository;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.shop.repository.*;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
@Service @Transactional
public class WarehouseService{
 private com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService shippingInvoices;
 @org.springframework.beans.factory.annotation.Autowired void shippingInvoices(com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService service){this.shippingInvoices=service;}
 public record OrderNumbers(long purchaseId,WarehouseOrder order,boolean trackingEditable){}
 @Transactional(readOnly=true) public List<OrderNumbers> numbers(List<Long> ids){if(ids.size()>500)throw new IllegalArgumentException("한 번에 최대 500개 상품을 조회할 수 있습니다.");var indexed=orderSearch.findByPurchaseIdIn(ids).stream().collect(Collectors.toMap(WarehouseOrder::getPurchaseId,Function.identity()));return purchases.findAllById(ids).stream().map(p->new OrderNumbers(p.getPurchaseId(),indexed.get(p.getPurchaseId()),true)).toList();}
 @Transactional(readOnly=true) public boolean trackingEditable(WarehouseOrder order){return true;}
 @Transactional(readOnly=true) public Set<Long> matchingPurchaseIds(String query){return orderSearch.search(query.strip(),WarehouseOrder.key(query),"ALL",null,null,org.springframework.data.domain.Pageable.unpaged()).stream().map(v->v.order().getPurchaseId()).filter(Objects::nonNull).collect(Collectors.toSet());}
 private final com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository orderSearch;private final WarehouseOrderRepository orders;private final WarehouseReceiptRepository receipts;private final AgencyOrderRepository purchases;private final PurchaseFulfillmentRepository fulfillments;
 public WarehouseService(WarehouseOrderRepository orders,WarehouseReceiptRepository receipts,AgencyOrderRepository purchases,PurchaseFulfillmentRepository fulfillments,com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository orderSearch){this.orderSearch=orderSearch;this.orders=orders;this.receipts=receipts;this.purchases=purchases;this.fulfillments=fulfillments;}
 @Transactional(readOnly=true) public List<com.zik00.shop.dto.mypage.WarehouseOrderView> orders(String query,String type){return orders(query,type,null,null);}
 @Transactional(readOnly=true) public List<com.zik00.shop.dto.mypage.WarehouseOrderView> orders(String query,String type,Long memberId,Long purchaseId){if(!Set.of("ALL","DELIVERY","PURCHASE").contains(type)||memberId!=null&&memberId<=0||purchaseId!=null&&purchaseId<=0)throw new IllegalArgumentException("주문서 검색 조건을 확인해 주세요.");return orderSearch.search(query.strip(),WarehouseOrder.key(query),type,memberId,purchaseId,PageRequest.of(0,100));}
 public WarehouseOrder registerPurchase(long id){var p=purchases.findById(id).orElseThrow(()->new IllegalArgumentException("결제 상품이 없습니다."));if("취소".equals(p.getOrderStatus())||Set.of("국내 배송비","국제배송비(예상)","구매대행 수수료","관부가세(예상)").contains(p.getProductName()))throw new IllegalArgumentException("입고용 주문서로 등록할 수 없는 결제 상품입니다.");return orders.findByPurchaseId(id).orElseGet(()->orders.save(new WarehouseOrder(p.getMemberId(),id,"PURCHASE",p.getProductName())));}
 public ReceiptView update(long id,ReceiptDetails request){var receipt=receipt(id);version(receipt.getVersion(),request.version());receipt.updateDetails(request.productName(),clean(request.trackingNumber()),clean(request.externalOrderNumber()),request.memo(),request.quantity());return view(receipt,receipt.getWarehouseOrderId()==null?null:order(receipt.getWarehouseOrderId()));}
 public int importPurchases(){int added=0;var existing=orders.findAll().stream().map(WarehouseOrder::getPurchaseId).filter(Objects::nonNull).collect(Collectors.toSet());for(var p:purchases.findAllProducts()){if(existing.contains(p.getPurchaseId()))continue;if("취소".equals(p.getOrderStatus()))continue;orders.save(new WarehouseOrder(p.getMemberId(),p.getPurchaseId(),"PURCHASE",p.getProductName()));added++;}return added;}
 @Transactional(readOnly=true) public WarehouseOrder findOrder(long id){return order(id);}
 public WarehouseOrder references(long id,References r){var o=order(id);version(o.getVersion(),r.version());if("DELIVERY".equals(o.getServiceType())&&(r.localTrackingNumber()==null||r.localTrackingNumber().isBlank()))throw new IllegalArgumentException("배송대행은 현지 운송장이 필요합니다.");o.references(r.localTrackingNumber(),r.externalOrderNumber(),r.carrier());return o;}
 @Transactional(readOnly=true) public List<ReceiptView> receipts(String q,String state){var found=receipts.search(q.strip(),state,PageRequest.of(0,200));var refs=orders.findAllById(found.stream().map(WarehouseReceipt::getWarehouseOrderId).filter(Objects::nonNull).distinct().toList()).stream().collect(Collectors.toMap(WarehouseOrder::getId,Function.identity()));return found.stream().map(r->view(r,refs.get(r.getWarehouseOrderId()))).toList();}
 public ReceiptView receive(Arrival r){var receipt=new WarehouseReceipt(r.productName(),clean(r.trackingNumber()),clean(r.externalOrderNumber()),r.memo(),r.quantity(),r.receivedAt(),Instant.now());if(r.warehouseOrderId()!=null){var order=order(r.warehouseOrderId());active(order);receipt.match(order.getId());}receipts.save(receipt);return view(receipt,receipt.getWarehouseOrderId()==null?null:order(receipt.getWarehouseOrderId()));}
 public ReceiptView match(long id,Match request){var r=receipt(id);version(r.getVersion(),request.version());if(r.getWarehouseOrderId()!=null)throw new IllegalArgumentException("기존 매칭을 해제한 후 다시 연결해 주세요.");var o=order(request.warehouseOrderId());active(o);r.match(o.getId());return view(r,o);}
 public ReceiptView unmatch(long id,long v){var r=receipt(id);version(r.getVersion(),v);r.unmatch();return view(r,null);}
 public ReceiptView dispatch(long id,long v){var r=receipt(id);version(r.getVersion(),v);if(r.getWarehouseOrderId()==null)throw new IllegalArgumentException("매칭 후 출고해 주세요.");var o=order(r.getWarehouseOrderId());active(o);if(o.getPurchaseId()!=null){var f=fulfillments.findById(o.getPurchaseId()).orElse(null);if(f!=null&&f.hasPendingExtraPayment())throw new IllegalArgumentException("추가 배송비 결제를 확인한 후 출고해 주세요.");}if(shippingInvoices!=null)shippingInvoices.requireSettled(o.getId());r.dispatch(Instant.now());return view(r,o);}
 public void dispatchForPurchase(long purchaseId){var order=orders.findByPurchaseId(purchaseId).orElseThrow(()->new IllegalArgumentException("입고용 주문서를 등록하고 실측 배송비를 확인한 후 출고해 주세요."));var found=receipts.findByWarehouseOrderIdIn(List.of(order.getId()));if(found.isEmpty())throw new IllegalArgumentException("매칭된 입고 기록이 없습니다.");for(var receipt:found)if(receipt.getDispatchedAt()==null){if(shippingInvoices!=null)shippingInvoices.requireSettled(order.getId());receipt.dispatch(Instant.now());}}
 private void active(WarehouseOrder o){if(o.getPurchaseId()!=null){var p=purchases.findById(o.getPurchaseId()).orElseThrow(()->new IllegalArgumentException("연결 주문이 없습니다."));if(Set.of("취소","국제 배송중","배송완료").contains(p.getOrderStatus()))throw new IllegalArgumentException("취소되었거나 출고된 주문은 새 입고·매칭을 할 수 없습니다.");}}
 private WarehouseOrder order(long id){return orders.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"주문서가 없습니다."));}
 private WarehouseReceipt receipt(long id){return receipts.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"입고 건이 없습니다."));}
 private void version(long actual,long expected){if(actual!=expected)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 작업자가 수정했습니다. 새로 조회해 주세요.");}
 private String clean(String s){return s==null?"":s.strip();}
 private ReceiptView view(WarehouseReceipt r,WarehouseOrder o){return new ReceiptView(r,o,r.storageDays(Instant.now()),r.getDispatchedAt()!=null?"DISPATCHED":o==null?"NO_DATA":"MATCHED");}
}
