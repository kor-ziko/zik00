package com.zik00.admin.repository.agency_management.fulfillment;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Parcel;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface ParcelRepository extends JpaRepository<Parcel,Long> {
    @Query("select p from FulfillmentParcel p join p.orderIds o where o=:orderId") Optional<Parcel> forOrder(long orderId);
    List<Parcel> findTop200ByOrderByIdDesc();
    List<Parcel> findTop100ByMemberIdOrderByIdDesc(long memberId);
}
