package com.zik00.shop.repository.search;
import com.zik00.shop.domain.search.DiscoveryProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DiscoveryProductRepository extends JpaRepository<DiscoveryProduct,String>{
    List<DiscoveryProduct> findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc(String country);
}
