package com.zik00.shop.repository;

import java.util.List;

import com.zik00.shop.domain.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    boolean existsByOrderNumber(String orderNumber);

    boolean existsByOrderNumberAndMemberId(String orderNumber, long memberId);

    @Query("""
            select p
            from Purchase p
            where p.memberId = ?1
              and p.productName not in ('국내 배송비', '국제배송비(예상)', '구매대행 수수료', '관부가세(예상)')
            order by p.orderedDate desc, p.purchaseId desc
            """)
    List<Purchase> findUserPurchases(long memberId);

    @Query("""
            select count(p)
            from Purchase p
            where p.memberId = ?1
              and p.orderStatus like concat('%', ?2, '%')
              and p.productName not in ('국내 배송비', '국제배송비(예상)', '구매대행 수수료', '관부가세(예상)')
            """)
    long countUserOrdersByStatus(long memberId, String orderStatus);
}
