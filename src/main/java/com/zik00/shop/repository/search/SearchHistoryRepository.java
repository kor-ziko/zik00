package com.zik00.shop.repository.search;
import com.zik00.shop.domain.search.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SearchHistoryRepository extends JpaRepository<SearchHistory,Long>{
    List<SearchHistory> findTop100ByOwnerIdOrderByCreatedAtDesc(long ownerId);
    Optional<SearchHistory> findByIdAndOwnerId(long id,long ownerId);
    void deleteByOwnerId(long ownerId);
}
