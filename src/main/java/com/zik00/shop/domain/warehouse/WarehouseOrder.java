package com.zik00.shop.domain.warehouse;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
@Getter @Entity @Table(name="warehouse_order",indexes={@Index(name="idx_warehouse_order_member",columnList="memberId"),@Index(name="idx_warehouse_order_tracking",columnList="trackingKey"),@Index(name="idx_warehouse_order_external",columnList="externalOrderKey")},uniqueConstraints=@UniqueConstraint(name="uk_warehouse_order_purchase",columnNames="purchaseId"))
public class WarehouseOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Version private long version;
 private Long purchaseId;
 private long memberId;
 @Column(nullable=false,length=20) private String serviceType;
 @Column(nullable=false,length=255) private String productName;
 @Column(length=100) private String localTrackingNumber;
 @Column(length=100) private String externalOrderNumber;
 @Column(length=30) private String carrier;
 @Column(length=100) private String trackingKey;
 @Column(length=100) private String externalOrderKey;
 @Column(nullable=false) private Instant requestedAt;
 protected WarehouseOrder(){}
 public WarehouseOrder(long memberId,Long purchaseId,String serviceType,String productName){this.memberId=memberId;this.purchaseId=purchaseId;this.productName=productName;this.serviceType=serviceType;this.requestedAt=Instant.now();}
 public void references(String tracking,String external){localTrackingNumber=clean(tracking);externalOrderNumber=clean(external);trackingKey=key(tracking);externalOrderKey=key(external);}
 public void references(String tracking,String external,String carrier){
  String normalized=carrier==null?this.carrier:carrier.strip();
  if(normalized!=null&&!normalized.isEmpty())try{ShippingCarrier.valueOf(normalized);}catch(IllegalArgumentException invalid){throw new IllegalArgumentException("지원하지 않는 택배사입니다.");}
  references(tracking,external);this.carrier=normalized;
 }
 public static String key(String value){return clean(value).replaceAll("[\\s\\p{Pd}]", "").toUpperCase(java.util.Locale.ROOT);}
 private static String clean(String v){if(v==null)return "";String s=v.strip();if(s.length()>100||s.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("번호는 제어문자 없이 100자 이내로 입력해 주세요.");return s;}
}
