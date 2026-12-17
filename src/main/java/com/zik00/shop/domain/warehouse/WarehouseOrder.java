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
 @Column(length=2000) private String localTrackingNumber;
 @Column(length=2000) private String externalOrderNumber;
 @com.fasterxml.jackson.annotation.JsonIgnore
 @ElementCollection(fetch=FetchType.EAGER)
 @CollectionTable(name="warehouse_order_reference",joinColumns=@JoinColumn(name="warehouse_order_id"))
 @Column(name="reference_key",length=102,nullable=false,unique=true)
 private java.util.Set<String> referenceKeys=new java.util.HashSet<>();
 @Column(length=30) private String carrier;
 @Column(length=100) private String trackingKey;
 @Column(length=100) private String externalOrderKey;
 @Column(nullable=false) private Instant requestedAt;
 protected WarehouseOrder(){}
 public WarehouseOrder(long memberId,Long purchaseId,String serviceType,String productName){this.memberId=memberId;this.purchaseId=purchaseId;this.productName=productName;this.serviceType=serviceType;this.requestedAt=Instant.now();}
 public void references(String tracking,String external){
  var tracks=numbers(tracking);var merchant=numbers(external);
  localTrackingNumber=String.join("\n",tracks);externalOrderNumber=String.join("\n",merchant);
  trackingKey=tracks.isEmpty()?"":key(tracks.getFirst());externalOrderKey=merchant.isEmpty()?"":key(merchant.getFirst());
  referenceKeys.clear();tracks.forEach(n->referenceKeys.add("T:"+key(n)));merchant.forEach(n->referenceKeys.add("O:"+key(n)));
 }
 public static java.util.List<String> numbers(String value){
  if(value==null||value.isBlank())return java.util.List.of();
  if(value.length()>2000)throw new IllegalArgumentException("번호는 총 2,000자 이내로 입력해 주세요.");
  var result=new java.util.ArrayList<String>();var seen=new java.util.HashSet<String>();
  for(String part:value.split("[\\r\\n,;]+")){if(part.isBlank())continue;String number=clean(part);String normalized=key(number);if(normalized.isBlank()||!seen.add(normalized))throw new IllegalArgumentException("비어 있거나 중복된 번호가 있습니다.");result.add(number);}
  if(result.size()>20)throw new IllegalArgumentException("종류별 번호는 최대 20개까지 등록할 수 있습니다.");return java.util.List.copyOf(result);
 }
 public java.util.List<String> getLocalTrackingNumbers(){return numbers(localTrackingNumber);}
 public java.util.List<String> getExternalOrderNumbers(){return numbers(externalOrderNumber);}
 public void references(String tracking,String external,String carrier){
  String normalized=carrier==null?this.carrier:carrier.strip();
  if(normalized!=null&&!normalized.isEmpty())try{ShippingCarrier.valueOf(normalized);}catch(IllegalArgumentException invalid){throw new IllegalArgumentException("지원하지 않는 택배사입니다.");}
  references(tracking,external);this.carrier=normalized;
 }
 public static String key(String value){return clean(value).replaceAll("[\\s\\p{Pd}]", "").toUpperCase(java.util.Locale.ROOT);}
 private static String clean(String v){if(v==null)return "";String s=v.strip();if(s.length()>100||s.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("번호는 제어문자 없이 100자 이내로 입력해 주세요.");return s;}
}
