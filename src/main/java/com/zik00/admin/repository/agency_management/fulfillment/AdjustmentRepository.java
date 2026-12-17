package com.zik00.admin.repository.agency_management.fulfillment;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Adjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AdjustmentRepository extends JpaRepository<Adjustment,Long> {
    List<Adjustment> findByWarehouseOrderIdIn(Collection<Long> ids);
    List<Adjustment> findTop200ByOrderByIdDesc();
    List<Adjustment> findTop100ByMemberIdOrderByIdDesc(long memberId);
    boolean existsByEvidenceAndStateNot(String evidence,String state);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from FulfillmentAdjustment a where a.id=:id")
    Optional<Adjustment> locked(long id);
}
