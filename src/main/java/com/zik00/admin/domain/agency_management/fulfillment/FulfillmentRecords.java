package com.zik00.admin.domain.agency_management.fulfillment;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
import java.util.*;

public final class FulfillmentRecords {
    private FulfillmentRecords() {}
    @Getter @Entity(name="FulfillmentInspection") @Table(name="fulfillment_inspection")
    public static class Inspection {
        @Id private long receiptId;
        @Version private long version;
        private long receiptVersion;
        private int checkedQuantity;
        @Column(length=20,nullable=false) private String result;
        @Column(length=2000) private String memo;
        @Column(length=200) private String inspector;
        private Instant checkedAt;
        public Inspection() {}
        public Inspection(long id) {receiptId=id;}
        public void record(long receiptVersion,int quantity,String result,String memo,String actor) {
            this.receiptVersion=receiptVersion;checkedQuantity=quantity;this.result=result;this.memo=memo;inspector=actor;checkedAt=Instant.now();
        }
    }
    @Getter @Entity(name="FulfillmentParcel") @Table(name="fulfillment_parcel")
    public static class Parcel {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
        @Version private long version;
        private long memberId;
        @ElementCollection(fetch=FetchType.EAGER)
        @CollectionTable(name="fulfillment_parcel_order",joinColumns=@JoinColumn(name="parcel_id"),uniqueConstraints=@UniqueConstraint(columnNames="warehouse_order_id"))
        @Column(name="warehouse_order_id") private List<Long> orderIds=new ArrayList<>();
        @Column(length=2000) private String orderSnapshot;
        @Convert(converter=com.zik00.shop.config.PiiStringAttributeConverter.class)
        @Column(columnDefinition="LONGTEXT",nullable=false) private String destination;
        @Column(length=500,nullable=false) private String customerRequest;
        @Column(length=20,nullable=false) private String state="PACKING";
        @Column(length=100) private String carrier;
        @Column(length=100) private String trackingNumber;
        private Instant createdAt;
        private Instant shippedAt;
        private Instant deliveredAt;
        public Parcel() {}
        public Parcel(long member,List<Long> orders,String destination,String request) {
            memberId=member;orderIds.addAll(orders);orderSnapshot=orders.toString();this.destination=destination;customerRequest=request;createdAt=Instant.now();
        }
        public void ship(String carrier,String tracking) {this.carrier=carrier;trackingNumber=tracking;state="SHIPPED";shippedAt=Instant.now();}
        public void deliver() {state="DELIVERED";deliveredAt=Instant.now();}
        public void cancel() {state="CANCELED";orderIds.clear();}
    }
    @Getter @Entity(name="FulfillmentAdjustment") @Table(name="fulfillment_adjustment")
    public static class Adjustment {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
        @Version private long version;
        private long warehouseOrderId;
        private long memberId;
        @Column(length=10,nullable=false) private String kind;
        @Column(length=30,nullable=false) private String reason;
        @Column(length=3,nullable=false) private String currency;
        private long amount;
        @Column(length=20,nullable=false) private String state="PENDING";
        @Column(length=2000,nullable=false) private String memo;
        @Column(length=200,unique=true) private String evidence;
        @Column(length=100,unique=true) private String activePaymentId;
        @Column(length=200) private String completedBy;
        private Instant createdAt;
        private Instant completedAt;
        public Adjustment() {}
        public Adjustment(long order,long member,String kind,String reason,String currency,long amount,String memo) {
            warehouseOrderId=order;memberId=member;this.kind=kind;this.reason=reason;this.currency=currency;this.amount=amount;this.memo=memo;createdAt=Instant.now();
        }
        public void complete(String evidence,String actor) {this.evidence=evidence;completedBy=actor;state="CHARGE".equals(kind)?"PAID":"REFUNDED";completedAt=Instant.now();}
        public void cancel() {state="CANCELED";}
        public void startPayment(String paymentId) {activePaymentId=paymentId;state="PAYMENT_PENDING";}
        public void startRefund() {state="REFUND_PENDING";}
        public void resetPayment() {activePaymentId=null;state="PENDING";}
    }
    @Getter @Entity(name="FulfillmentEvent") @Table(name="fulfillment_event")
    public static class Event {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
        private long warehouseOrderId;
        @Column(length=40,nullable=false) private String action;
        @Column(length=2000,nullable=false) private String detail;
        @Column(length=200,nullable=false) private String actor;
        private Instant createdAt;
        public Event() {}
        public Event(long order,String action,String detail,String actor) {warehouseOrderId=order;this.action=action;this.detail=detail;this.actor=actor;createdAt=Instant.now();}
    }
}
