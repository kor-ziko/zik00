package com.zik00.admin.domain.agency_management.shipping;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
import java.math.BigDecimal;
@Getter @Entity @Table(name="shipping_invoice",uniqueConstraints=@UniqueConstraint(columnNames="warehouse_order_id"))
public class ShippingInvoice {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Version private long version;
 private long warehouseOrderId;private long memberId;private int weightGrams;
 @Column(precision=10,scale=2) private BigDecimal lengthCm;
 @Column(precision=10,scale=2) private BigDecimal widthCm;
 @Column(precision=10,scale=2) private BigDecimal heightCm;
 @Column(length=100) private String carrier;
 private long internationalFeeJpy;private long koreaFeeKrw;private long prepaidInternationalJpy;private long prepaidKoreaKrw;private long refundCreditJpy;private long refundCreditKrw;private long amountKrw;
 @Column(length=30) private String state;
 @Column(length=100,unique=true) private String activePaymentId;
 @Column(nullable=false) private Instant createdAt;
 protected ShippingInvoice(){}
 public ShippingInvoice(long order,long member,int grams,BigDecimal length,BigDecimal width,BigDecimal height,String carrier,long international,long korea,long prepaidJapan,long prepaidKorea,long amount){if(order<=0||member<=0||grams<=0||grams>1000000||length==null||width==null||height==null||length.signum()<=0||width.signum()<=0||height.signum()<=0||carrier==null||carrier.isBlank()||international<0||korea<0||prepaidJapan<0||prepaidKorea<0||amount<0)throw new IllegalArgumentException("포장 실측값과 배송비를 확인해 주세요.");warehouseOrderId=order;memberId=member;weightGrams=grams;lengthCm=length;widthCm=width;heightCm=height;this.carrier=carrier;internationalFeeJpy=international;koreaFeeKrw=korea;prepaidInternationalJpy=prepaidJapan;prepaidKoreaKrw=prepaidKorea;amountKrw=amount;refundCreditJpy=Math.max(0,prepaidJapan-international);refundCreditKrw=Math.max(0,prepaidKorea-korea);state=amount==0?"WAIVED":"PENDING";createdAt=Instant.now();}
 public boolean settled(){return "PAID".equals(state)||"WAIVED".equals(state);}
 public void startPayment(String paymentId){if(!"PENDING".equals(state))throw new IllegalArgumentException("결제 중이거나 이미 정산된 배송비입니다.");activePaymentId=paymentId;state="PAYMENT_PENDING";}
 public void paymentResult(String paymentId,boolean success,boolean test){if(!"PAYMENT_PENDING".equals(state)||!paymentId.equals(activePaymentId))throw new IllegalArgumentException("배송비 결제 상태를 다시 확인해 주세요.");if(success&&!test){state="PAID";}else{state="PENDING";activePaymentId=null;}}
}
