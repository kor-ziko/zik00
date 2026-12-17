package com.zik00.admin.service.agency_management.fulfillment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class LogisticsGuard {
    private final JdbcTemplate jdbc;
    public LogisticsGuard(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public void requireClear(long orderId){
        int blocked=jdbc.queryForObject("select count(*) from logistics_case where warehouse_order_id=? and (state not in ('REJECTED','CANCELED','COMPLETED') or (state='COMPLETED' and kind in ('RETURN','EXCHANGE')))",Integer.class,orderId);
        if(blocked>0)throw new IllegalArgumentException("반송·교환·사고 처리 중이거나 반송 완료된 주문입니다. 일반 포장·출고할 수 없습니다.");
    }
    public void requireTrackingAvailable(long parcelId,String tracking){
        String key=com.zik00.shop.domain.warehouse.WarehouseOrder.key(tracking);
        var registered=jdbc.query("select tracking_number from logistics_dispatch_label where parcel_id<>? union all select tracking_number from fulfillment_parcel where id<>? and tracking_number is not null",(r,n)->r.getString(1),parcelId,parcelId);
        if(registered.stream().anyMatch(n->key.equals(com.zik00.shop.domain.warehouse.WarehouseOrder.key(n))))throw new IllegalArgumentException("다른 포장에 사용한 송장입니다.");
        if(jdbc.queryForObject("select count(*) from logistics_dispatch_claim where tracking_key=? and parcel_id<>?",Integer.class,key,parcelId)>0)throw new IllegalArgumentException("이미 출고에 사용한 송장입니다.");
    }
    public void claimTracking(long parcelId,String tracking){
        requireTrackingAvailable(parcelId,tracking);
        try{jdbc.update("insert into logistics_dispatch_claim values(?,?)",com.zik00.shop.domain.warehouse.WarehouseOrder.key(tracking),parcelId);}
        catch(org.springframework.dao.DuplicateKeyException duplicate){throw new IllegalArgumentException("이미 출고 처리한 송장 또는 포장입니다.");}
    }
}
