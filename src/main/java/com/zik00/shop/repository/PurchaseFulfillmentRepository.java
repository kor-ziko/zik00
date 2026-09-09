package com.zik00.shop.repository;

import com.zik00.shop.domain.PurchaseFulfillment;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseFulfillmentRepository extends JpaRepository<PurchaseFulfillment, Long> {
    List<PurchaseFulfillment> findByPurchaseIdIn(Collection<Long> purchaseIds);
}
