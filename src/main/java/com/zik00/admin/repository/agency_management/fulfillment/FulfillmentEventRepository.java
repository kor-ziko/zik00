package com.zik00.admin.repository.agency_management.fulfillment;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FulfillmentEventRepository extends JpaRepository<Event,Long> {
    List<Event> findTop100ByWarehouseOrderIdOrderByIdDesc(long warehouseOrderId);
}
