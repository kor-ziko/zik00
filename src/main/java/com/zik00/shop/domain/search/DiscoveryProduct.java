package com.zik00.shop.domain.search;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;

@Getter @Entity @Table(name="discovery_product")
public class DiscoveryProduct {
    @Id @Column(length=80) private String id;
    private Long ownerId;
    @Column(length=2,nullable=false) private String country;
    @Column(length=80,nullable=false) private String mall;
    @Lob @Column(columnDefinition="LONGTEXT",nullable=false) private String detailJson;
    @Column(length=2000) private String imageSignature;
    private boolean manual;
    @Column(nullable=false) private Instant checkedAt;
    protected DiscoveryProduct() { }
    public DiscoveryProduct(String id,Long owner,String country,String mall,String json,boolean manual,String signature){this.id=id;this.ownerId=owner;this.country=country;this.mall=mall;this.detailJson=json;this.manual=manual;this.imageSignature=signature;this.checkedAt=Instant.now();}
}
