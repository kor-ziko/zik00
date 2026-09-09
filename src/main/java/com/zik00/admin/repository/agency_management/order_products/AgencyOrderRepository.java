package com.zik00.admin.repository.agency_management.order_products;

import com.zik00.shop.domain.Purchase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AgencyOrderRepository extends JpaRepository<Purchase, Long> {
    @Query("""
            select p from Purchase p
            where p.productName not in ('국내 배송비', '국제배송비(예상)', '구매대행 수수료', '관부가세(예상)')
            order by p.orderedDate desc, p.purchaseId desc
            """)
    List<Purchase> findAllProducts();
}
