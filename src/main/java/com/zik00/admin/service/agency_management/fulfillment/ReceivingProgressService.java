package com.zik00.admin.service.agency_management.fulfillment;

import com.zik00.admin.repository.agency_management.warehouse.*;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReceivingProgressService {
    public record Progress(long orderId,Integer expected,long received,long outstanding,long excess,String state) {}
    private final WarehouseAdminOrderRepository orders;
    private final WarehouseReceiptRepository receipts;
    private final AgencyOrderRepository purchases;
    private final JdbcTemplate jdbc;
    public ReceivingProgressService(WarehouseAdminOrderRepository orders,WarehouseReceiptRepository receipts,AgencyOrderRepository purchases,JdbcTemplate jdbc){this.orders=orders;this.receipts=receipts;this.purchases=purchases;this.jdbc=jdbc;}
    public Progress progress(WarehouseOrder order){
        Integer expected=order.getPurchaseId()==null?jdbc.query("select quantity from logistics_expected_quantity where warehouse_order_id=?",(r,n)->r.getInt(1),order.getId()).stream().findFirst().orElse(null):purchases.findById(order.getPurchaseId()).map(p->p.getQuantity()).orElse(null);
        long received=receipts.findByWarehouseOrderIdIn(java.util.List.of(order.getId())).stream().mapToLong(r->r.getQuantity()).sum();
        return calculate(order.getId(),expected,received);
    }
    public static Progress calculate(long id,Integer expected,long received){
        if(expected==null)return new Progress(id,null,received,0,0,"UNKNOWN");
        return new Progress(id,expected,received,Math.max(0,expected-received),Math.max(0,received-expected),received>expected?"EXCESS":received==expected?"COMPLETE":received==0?"WAITING":"PARTIAL");
    }
    public void requireComplete(long id){var p=progress(orders.findById(id).orElseThrow());if(!"COMPLETE".equals(p.state()))throw new IllegalArgumentException("예정 수량과 입고 수량을 확인해 주세요. 부분·초과·수량 미확인 입고는 출고할 수 없습니다.");}
    public String receivingStatus(WarehouseOrder order){return switch(progress(order).state()){case "PARTIAL"->"국내 부분입고";case "EXCESS","UNKNOWN"->"입고 수량확인";case "WAITING"->"입고 대기";default->"국내 입고완료";};}
    @org.springframework.transaction.annotation.Transactional public void refresh(long id){var order=orders.findById(id).orElseThrow();if(order.getPurchaseId()!=null)purchases.findById(order.getPurchaseId()).ifPresent(p->{if(!java.util.Set.of("국제 배송중","배송완료","취소","반송완료","교환완료").contains(p.getOrderStatus()))p.changeOrderStatus(receivingStatus(order));});}
    @org.springframework.transaction.annotation.Transactional
    public void declare(long id,int quantity,long version){
        var order=orders.locked(id).orElseThrow();if(order.getPurchaseId()!=null)throw new IllegalArgumentException("구매대행 예정 수량은 결제한 상품 수량을 사용합니다.");
        if(quantity<1||quantity>100000)throw new IllegalArgumentException("예정 수량은 1~100,000개입니다.");
        if(jdbc.queryForObject("select count(*) from fulfillment_parcel_order where warehouse_order_id=?",Integer.class,id)>0)throw new IllegalArgumentException("포장 후에는 예정 수량을 변경할 수 없습니다.");
        var current=jdbc.query("select version from logistics_expected_quantity where warehouse_order_id=? for update",(r,n)->r.getLong(1),id);
        if((current.isEmpty()?0:current.getFirst())!=version)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"예정 수량이 변경되었습니다. 새로 조회하세요.");
        if(current.isEmpty())jdbc.update("insert into logistics_expected_quantity values(?,?,1,?,?)",id,quantity,java.sql.Timestamp.from(Instant.now()),"ADMIN");
        else jdbc.update("update logistics_expected_quantity set quantity=?,version=version+1,updated_at=? where warehouse_order_id=?",quantity,java.sql.Timestamp.from(Instant.now()),id);
    }
}
