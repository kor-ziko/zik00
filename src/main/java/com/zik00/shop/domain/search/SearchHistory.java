package com.zik00.shop.domain.search;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
@Getter @Entity @Table(name="search_history",indexes=@Index(name="idx_search_history_owner",columnList="owner_id,created_at"))
public class SearchHistory {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private long ownerId;
    @Column(length=10,nullable=false) private String kind;
    @Column(length=2000,nullable=false) private String queryText;
    @Column(length=80) private String productId;
    @Column(length=2000) private String imageSignature;
    @Column(nullable=false) private Instant createdAt;
    protected SearchHistory(){}
    public SearchHistory(long owner,String kind,String query,String productId,String imageSignature){this.ownerId=owner;this.kind=kind;this.queryText=query;this.productId=productId;this.imageSignature=imageSignature;this.createdAt=Instant.now();}
}
