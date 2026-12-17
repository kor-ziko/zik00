package com.zik00.shop.repository;

import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.dto.mypage.WarehouseOrderView;
import com.zik00.shop.dto.mypage.WarehouseStorageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface WarehouseOrderRepository extends JpaRepository<WarehouseOrder, Long> {
    @Query("select distinct o from WarehouseOrder o where :token member of o.referenceKeys or (:kind='T' and o.trackingKey=:key) or (:kind='O' and o.externalOrderKey=:key)")
    List<WarehouseOrder> matchingReference(String token,String kind,String key);
    @Query("""
        select new com.zik00.shop.dto.mypage.WarehouseOrderView(o,p.orderNumber,m.name)
        from WarehouseOrder o
        left join Purchase p on p.purchaseId = o.purchaseId
        left join User m on m.memberId = o.memberId
        where (:type = 'ALL' or o.serviceType = :type)
          and (:q = '' or lower(p.orderNumber) like lower(concat('%', :q, '%'))
            or lower(m.name) like lower(concat('%', :q, '%'))
            or lower(o.productName) like lower(concat('%', :q, '%'))
            or (:key <> '' and o.trackingKey like concat('%', :key, '%'))
            or (:key <> '' and o.externalOrderKey like concat('%', :key, '%')) or (:key <> '' and exists (select 1 from WarehouseOrder ref join ref.referenceKeys rk where ref.id=o.id and rk like concat('%',:key,'%'))))
        order by o.id desc
        """)
    List<WarehouseOrderView> search(String q, String key, String type, Pageable pageable);

    @Query("""
        select new com.zik00.shop.dto.mypage.WarehouseStorageResponse(
            r.id,o.id,r.productName,r.quantity,coalesce(r.receivingCompletedAt,r.receivedAt),r.dispatchedAt)
        from WarehouseReceipt r, WarehouseOrder o
        where r.warehouseOrderId = o.id and o.memberId = :memberId
        order by r.receivedAt desc
        """)
    List<WarehouseStorageResponse> storage(long memberId, Pageable pageable);

    List<WarehouseOrder> findByMemberIdOrderByIdDesc(long memberId);
    List<WarehouseOrder> findByPurchaseIdIn(java.util.Collection<Long> ids);
    Optional<WarehouseOrder> findByPurchaseId(Long purchaseId);
}
