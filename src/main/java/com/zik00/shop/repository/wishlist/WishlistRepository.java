package com.zik00.shop.repository.wishlist;

import com.zik00.shop.domain.wishlist.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
    @org.springframework.data.jpa.repository.Query("select w.productId, count(distinct w.userId) from WishlistItem w where w.productId in :ids group by w.productId")
    List<Object[]> popularity(@org.springframework.data.repository.query.Param("ids") java.util.Collection<String> ids);
    List<WishlistItem> findByUserIdOrderByCreatedAtDescIdDesc(long userId);

    Optional<WishlistItem> findByUserIdAndProductId(long userId, String productId);

    boolean existsByUserIdAndProductId(long userId, String productId);

    long countByUserId(long userId);

    void deleteByUserIdAndProductId(long userId, String productId);
}
