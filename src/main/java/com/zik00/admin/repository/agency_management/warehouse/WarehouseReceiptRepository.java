package com.zik00.admin.repository.agency_management.warehouse;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;
import org.springframework.data.jpa.repository.Query;
public interface WarehouseReceiptRepository extends JpaRepository<WarehouseReceipt,Long>{
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select r from WarehouseReceipt r where r.id=:id") Optional<WarehouseReceipt> locked(long id);
 List<WarehouseReceipt> findByWarehouseOrderIdIsNullAndDispatchedAtIsNull();
@Query("select r from WarehouseReceipt r where (:state = 'ALL' or (:state = 'NO_DATA' and r.warehouseOrderId is null and r.dispatchedAt is null) or (:state = 'MATCHED' and r.warehouseOrderId is not null and r.dispatchedAt is null) or (:state = 'DISPATCHED' and r.dispatchedAt is not null)) and (:q = '' or lower(r.productName) like lower(concat('%', :q, '%')) or lower(r.trackingNumber) like lower(concat('%', :q, '%')) or lower(r.externalOrderNumber) like lower(concat('%', :q, '%'))) order by r.receivedAt desc, r.id desc")
 List<WarehouseReceipt> search(String q,String state,Pageable pageable);
 List<WarehouseReceipt> findAllByOrderByReceivedAtDesc(Pageable pageable);List<WarehouseReceipt> findByWarehouseOrderIdIn(Collection<Long> ids);boolean existsByWarehouseOrderId(Long id);}
