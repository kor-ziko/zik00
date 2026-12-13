package com.zik00.admin.repository.agency_management.shipping;
import com.zik00.admin.domain.agency_management.shipping.ShippingInvoice;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ShippingInvoiceRepository extends JpaRepository<ShippingInvoice,Long>{
 Optional<ShippingInvoice> findByWarehouseOrderId(long id);
 List<ShippingInvoice> findTop100ByOrderByIdDesc();
 List<ShippingInvoice> findTop100ByMemberIdOrderByIdDesc(long memberId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select i from ShippingInvoice i where i.id=:id") Optional<ShippingInvoice> locked(long id);
}
