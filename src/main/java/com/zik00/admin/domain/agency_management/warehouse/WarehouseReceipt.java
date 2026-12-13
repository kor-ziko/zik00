package com.zik00.admin.domain.agency_management.warehouse;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.*;
import java.time.temporal.ChronoUnit;
@Getter @Entity @Table(name="warehouse_receipt",indexes={@Index(name="idx_warehouse_receipt_order",columnList="warehouseOrderId"),@Index(name="idx_warehouse_receipt_arrival",columnList="receivedAt")})
public class WarehouseReceipt {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Version private long version;
 private Long warehouseOrderId;
 @Column(nullable=false,length=255) private String productName;
 @Column(length=100) private String trackingNumber;
 @Column(length=100) private String externalOrderNumber;
 @Column(length=1000) private String memo;
 @Column(nullable=false) private Instant receivedAt;
 private Instant dispatchedAt;
 private int quantity;
 protected WarehouseReceipt(){}
 public WarehouseReceipt(String product,String tracking,String external,String memo,int quantity,Instant receivedAt,Instant now){
  if(receivedAt==null||receivedAt.isAfter(now)||quantity<1||quantity>100000||product==null||product.isBlank())throw new IllegalArgumentException("입고일시·상품명·수량을 확인해 주세요.");
  this.productName=product.strip();this.trackingNumber=tracking;this.externalOrderNumber=external;this.memo=memo;this.quantity=quantity;this.receivedAt=receivedAt;
 }
 public void updateDetails(String product,String tracking,String external,String memo,int quantity){if(dispatchedAt!=null)throw new IllegalArgumentException("출고된 입고 건은 변경할 수 없습니다.");if(product==null||product.isBlank()||product.length()>255||quantity<1||quantity>100000)throw new IllegalArgumentException("상품명과 수량을 확인해 주세요.");this.productName=product.strip();this.trackingNumber=tracking;this.externalOrderNumber=external;this.memo=memo;this.quantity=quantity;}
 public void match(long orderId){if(dispatchedAt!=null)throw new IllegalArgumentException("출고된 입고 건은 변경할 수 없습니다.");warehouseOrderId=orderId;}
 public void unmatch(){if(dispatchedAt!=null)throw new IllegalArgumentException("출고된 입고 건은 변경할 수 없습니다.");warehouseOrderId=null;}
 public void dispatch(Instant at){if(warehouseOrderId==null)throw new IllegalArgumentException("주문서 매칭 후 출고해 주세요.");if(dispatchedAt!=null)throw new IllegalArgumentException("이미 출고된 입고 건입니다.");if(at.isBefore(receivedAt))throw new IllegalArgumentException("출고일시는 입고일시 이후여야 합니다.");dispatchedAt=at;}
 public long storageDays(Instant now){return Math.max(0,ChronoUnit.DAYS.between(receivedAt.atZone(ZoneId.of("Asia/Tokyo")).toLocalDate(),(dispatchedAt==null?now:dispatchedAt).atZone(ZoneId.of("Asia/Tokyo")).toLocalDate()));}
}
