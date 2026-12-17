package com.zik00.admin.repository.agency_management.warehouse;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.dto.mypage.WarehouseOrderView;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import java.util.List;
public interface WarehouseAdminOrderRepository extends JpaRepository<WarehouseOrder,Long>{
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select o from WarehouseOrder o where o.id=:id") java.util.Optional<WarehouseOrder> locked(long id);
 List<WarehouseOrder> findByPurchaseIdIn(java.util.Collection<Long> purchaseIds);
 @Query("""
 select new com.zik00.shop.dto.mypage.WarehouseOrderView(o,p.orderNumber,m.name)
 from WarehouseOrder o left join Purchase p on p.purchaseId=o.purchaseId left join User m on m.memberId=o.memberId
 where (:type='ALL' or o.serviceType=:type)
 and (:memberId is null or o.memberId=:memberId) and (:purchaseId is null or o.purchaseId=:purchaseId)
 and (:q='' or lower(p.orderNumber) like lower(concat('%',:q,'%')) or lower(concat('WH-',cast(o.id as string))) like lower(concat('%',:q,'%')) or lower(m.name) like lower(concat('%',:q,'%')) or lower(o.productName) like lower(concat('%',:q,'%'))
 or (:key<>'' and o.trackingKey like concat('%',:key,'%'))
 or (:key<>'' and o.externalOrderKey like concat('%',:key,'%')) or (:key <> '' and exists (select 1 from WarehouseOrder ref join ref.referenceKeys rk where ref.id=o.id and rk like concat('%',:key,'%'))))
 order by o.id desc
 """)
 List<WarehouseOrderView> search(String q,String key,String type,Long memberId,Long purchaseId,Pageable page);
}
