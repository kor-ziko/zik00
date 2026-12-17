package com.zik00.shop.domain.search;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
@Getter @Entity @Table(name="comparison_review")
public class ComparisonReview {
 @Id @Column(length=64) private String fingerprint;
 @Version private long version;
 @Lob @Column(columnDefinition="LONGTEXT",nullable=false) private String costsJson;
 @Column(length=1500,nullable=false) private String evidence;
 @Column(length=200,nullable=false) private String reviewer;
 @Column(nullable=false) private Instant checkedAt;
 @Column(nullable=false) private Instant expiresAt;
 protected ComparisonReview(){}
 public ComparisonReview(String fingerprint){this.fingerprint=fingerprint;}
 public void record(String costs,String evidence,String reviewer,Instant expires){costsJson=costs;this.evidence=evidence;this.reviewer=reviewer;checkedAt=Instant.now();expiresAt=expires;}
}
