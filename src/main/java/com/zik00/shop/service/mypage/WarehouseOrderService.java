package com.zik00.shop.service.mypage;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.*;
import com.zik00.shop.dto.mypage.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class WarehouseOrderService{
 @org.springframework.beans.factory.annotation.Autowired private com.zik00.admin.service.agency_management.warehouse.WarehouseMatchingService matching;
 private com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService workflow;
 @org.springframework.beans.factory.annotation.Autowired void workflow(com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService service){workflow=service;}

 private final WarehouseOrderRepository orders;private final PurchaseRepository purchases;private final AuthenticatedUserService auth;
 public WarehouseOrderService(WarehouseOrderRepository orders,PurchaseRepository purchases,AuthenticatedUserService auth){this.orders=orders;this.purchases=purchases;this.auth=auth;}
 @Transactional(readOnly=true) public List<WarehouseOrder> mine(){return orders.findByMemberIdOrderByIdDesc(auth.getCurrentUser().getMemberId());}
 @Transactional(readOnly=true) public List<WarehouseStorageResponse> storage(){return orders.storage(auth.getCurrentUser().getMemberId(),org.springframework.data.domain.PageRequest.of(0,200));}
 public WarehouseOrder create(WarehouseOrderRequest r){long member=auth.getCurrentUser().getMemberId();if("DELIVERY".equals(r.serviceType())&&(r.localTrackingNumber()==null||r.localTrackingNumber().isBlank()))throw new IllegalArgumentException("배송대행은 한국 현지 운송장 번호가 필요합니다.");
  if("PURCHASE".equals(r.serviceType())&&r.purchaseId()==null)throw new IllegalArgumentException("구매대행은 기존 결제 주문을 연결해 주세요.");
  String product=r.productName().strip();if(r.purchaseId()!=null){var purchase=purchases.findById(r.purchaseId()).filter(p->p.getMemberId()==member).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(orders.findByPurchaseId(r.purchaseId()).isPresent())throw new IllegalArgumentException("이미 등록된 주문입니다.");if(!"PURCHASE".equals(r.serviceType()))throw new IllegalArgumentException("결제 주문은 구매대행으로 연결해 주세요.");product=purchase.getProductName();}
  var order=new WarehouseOrder(member,r.purchaseId(),r.serviceType(),product);order.references(r.localTrackingNumber(),r.externalOrderNumber());orders.saveAndFlush(order);matching.referencesChanged(order);return order;
 }
 public WarehouseOrder update(long id,WarehouseReferenceRequest r){var order=orders.findById(id).filter(o->o.getMemberId()==auth.getCurrentUser().getMemberId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  if(workflow!=null)workflow.requireReceiptEditable(id);
  // Reference changes are restricted to this authenticated member’s own order.
  if("DELIVERY".equals(order.getServiceType())&&(r.localTrackingNumber()==null||r.localTrackingNumber().isBlank()))throw new IllegalArgumentException("현지 운송장 번호를 입력해 주세요.");
  order.references(r.localTrackingNumber(),r.externalOrderNumber()==null?order.getExternalOrderNumber():r.externalOrderNumber());matching.referencesChanged(order);return order;
 }
}
