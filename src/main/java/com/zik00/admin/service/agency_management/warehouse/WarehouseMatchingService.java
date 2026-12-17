package com.zik00.admin.service.agency_management.warehouse;

import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseReceiptRepository;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.WarehouseOrderRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class WarehouseMatchingService {
 private final WarehouseOrderRepository orders;
 private final WarehouseReceiptRepository receipts;
 private final AgencyOrderRepository purchases;
 private final ObjectProvider<FulfillmentWorkflowService> workflow;
 public WarehouseMatchingService(WarehouseOrderRepository orders,WarehouseReceiptRepository receipts,AgencyOrderRepository purchases,ObjectProvider<FulfillmentWorkflowService> workflow){this.orders=orders;this.receipts=receipts;this.purchases=purchases;this.workflow=workflow;}
 public Optional<WarehouseOrder> candidate(String tracking,String merchant){
  Set<Long> ids=new HashSet<>();WarehouseOrder candidate=null;
  for(var entry:Map.of("T",tracking==null?"":tracking,"O",merchant==null?"":merchant).entrySet()){
   if(entry.getValue().isBlank())continue;
   String key=WarehouseOrder.key(entry.getValue());
   for(var order:orders.matchingReference(entry.getKey()+":"+key,entry.getKey(),key)){ids.add(order.getId());candidate=order;}
  }
  if(ids.size()!=1||candidate==null)return Optional.empty();
  if(candidate.getPurchaseId()!=null){var purchase=purchases.findById(candidate.getPurchaseId()).orElse(null);if(purchase==null||Set.of("취소","국제 배송중","배송완료").contains(purchase.getOrderStatus()))return Optional.empty();}
  return Optional.of(candidate);
 }
 public void autoMatch(WarehouseReceipt receipt,Instant completedAt){
  if(receipt.getWarehouseOrderId()!=null||receipt.getDispatchedAt()!=null)return;
  candidate(receipt.getTrackingNumber(),receipt.getExternalOrderNumber()).ifPresent(order->{
   var service=workflow.getObject();service.requireReceiptEditable(order.getId());receipt.completeReceiving(order.getId(),completedAt);
   receipts.saveAndFlush(receipt);service.received(order.getId(),receipt.getId());
  });
 }
 public void referencesChanged(WarehouseOrder order){
  orders.flush();
  // A later merchant/tracking registration can identify previously unknown cargo.
  for(var receipt:receipts.findByWarehouseOrderIdIsNullAndDispatchedAtIsNull()){
   var candidate=candidate(receipt.getTrackingNumber(),receipt.getExternalOrderNumber());
   if(candidate.isPresent()&&candidate.get().getId().equals(order.getId()))autoMatch(receipt,Instant.now());
  }
 }
}
