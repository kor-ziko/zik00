package com.zik00.shop.service.payment;
import com.zik00.admin.repository.agency_management.shipping.ShippingInvoiceRepository;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository;
import com.zik00.shop.repository.*;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.domain.payment.PaymentTransaction;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.dto.payment.PaymentMethodResponse;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service
public class ShippingPaymentService {
 private com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService workflow;
 @org.springframework.beans.factory.annotation.Autowired void workflow(com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService service){workflow=service;}

 private CountryPaymentMethods countryPaymentMethods;
 @org.springframework.beans.factory.annotation.Autowired void countryPaymentMethods(CountryPaymentMethods value){this.countryPaymentMethods=value;}
 public record Prepared(String paymentId,long totalAmount,String currency,boolean paymentEnabled,boolean testSimulationEnabled,List<PaymentMethodResponse> paymentMethods){}
 private final ShippingInvoiceRepository invoices;private final WarehouseAdminOrderRepository orders;private final PurchaseRepository purchases;private final PurchaseFulfillmentRepository fulfillments;private final PaymentTransactionRepository transactions;private final PendingPaymentStore pending;private final EximbayGateway gateway;private final AuthenticatedUserService auth;
 public ShippingPaymentService(ShippingInvoiceRepository invoices,WarehouseAdminOrderRepository orders,PurchaseRepository purchases,PurchaseFulfillmentRepository fulfillments,PaymentTransactionRepository transactions,PendingPaymentStore pending,EximbayGateway gateway,AuthenticatedUserService auth){this.invoices=invoices;this.orders=orders;this.purchases=purchases;this.fulfillments=fulfillments;this.transactions=transactions;this.pending=pending;this.gateway=gateway;this.auth=auth;}
 @Transactional public Prepared prepare(long id,String country){var invoice=invoices.locked(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(invoice.getMemberId()!=auth.getCurrentUser().getMemberId())throw new ResponseStatusException(HttpStatus.NOT_FOUND);if(!gateway.configured())throw new IllegalArgumentException("결제 서비스가 설정되지 않았습니다. 고객센터에 문의해 주세요.");if(invoice.settled())throw new IllegalArgumentException("이미 정산된 배송비입니다.");if("PAYMENT_PENDING".equals(invoice.getState())){var existing=pending.find(invoice.getActivePaymentId()).orElseThrow(()->new IllegalArgumentException("이전 배송비 결제 결과를 관리자에게 확인해 주세요. 중복 결제를 시작하지 않았습니다."));return prepared(existing.paymentId(),existing.totalAmount(),existing.countryCode());}if(invoice.getAmountKrw()<=0)throw new IllegalArgumentException("결제할 배송비가 없습니다.");String paymentId="shipping"+UUID.randomUUID().toString().replace("-","");var item=new PendingPaymentStore.PendingItem(-id,"SHIPPING-INVOICE-"+id,"포장 실측 배송비 #"+id,null,null,invoice.getAmountKrw(),1,invoice.getAmountKrw(),Map.of(),invoice.getWeightGrams(),0,invoice.getAmountKrw(),"KRW");pending.save(new PendingPaymentStore.PendingPayment(paymentId,invoice.getMemberId(),0,"포장 실측 배송비 #"+id,invoice.getAmountKrw(),"KRW",country,List.of(item),0,0,0,0,id));invoice.startPayment(paymentId);return prepared(paymentId,invoice.getAmountKrw(),country);}
 private Prepared prepared(String id,long amount,String country){return new Prepared(id,amount,"KRW",gateway.configured(),gateway.testSimulationEnabled(),countryPaymentMethods.forCountry(country));}
 @Transactional public void result(PendingPaymentStore.PendingPayment payment,EximbayGateway.Result result,boolean test){var invoice=invoices.locked(payment.shippingInvoiceId()).orElseThrow();if(payment.memberId()!=invoice.getMemberId()||payment.totalAmount()!=invoice.getAmountKrw()||result.amount()!=invoice.getAmountKrw()||!"KRW".equals(result.currency())||!Objects.equals(invoice.getActivePaymentId(),payment.paymentId()))throw new IllegalArgumentException("배송비 청구서와 결제 승인 정보가 일치하지 않습니다.");boolean success=result.state()==EximbayGateway.PaymentState.PAID;invoice.paymentResult(payment.paymentId(),success,test);if(success){transactions.save(new PaymentTransaction(payment.paymentId(),payment.memberId(),result.amount(),result.currency(),test?"TEST_PAID":"PAID"));if(!test){var order=orders.findById(invoice.getWarehouseOrderId()).orElseThrow();if(order.getPurchaseId()!=null){var fulfillment=fulfillments.findById(order.getPurchaseId()).orElse(null);if(fulfillment!=null&&(workflow==null||workflow.relatedOrders(order.getId()).size()==1)){fulfillment.recordActualWeight(invoice.getWeightGrams(),invoice.getInternationalFeeJpy());if(fulfillment.hasPendingExtraPayment())fulfillment.markExtraPaymentPaid();}purchases.findById(order.getPurchaseId()).filter(p->"추가결제대기".equals(p.getOrderStatus())).ifPresent(p->p.changeOrderStatus("국내 입고완료"));}}}pending.delete(payment.paymentId());}
}
