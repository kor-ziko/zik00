package com.zik00.admin.repository.agency_management.fulfillment;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Inspection;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InspectionRepository extends JpaRepository<Inspection,Long> {}
