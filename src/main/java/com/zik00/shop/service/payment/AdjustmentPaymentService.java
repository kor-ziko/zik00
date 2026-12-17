package com.zik00.shop.service.payment;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Event;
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
public class AdjustmentPaymentService {
    public record Prepared(String paymentId,long totalAmount,String currency,boolean paymentEnabled,boolean testSimulationEnabled,List<PaymentMethodResponse> paymentMethods) {}
    private final AdjustmentRepository adjustments;private final PendingPaymentStore pending;private final EximbayGateway gateway;
    private final AuthenticatedUserService auth;private final CountryPaymentMethods methods;private final PaymentTransactionRepository transactions;private final FulfillmentEventRepository events;
    public AdjustmentPaymentService(AdjustmentRepository adjustments,PendingPaymentStore pending,EximbayGateway gateway,AuthenticatedUserService auth,CountryPaymentMethods methods,PaymentTransactionRepository transactions,FulfillmentEventRepository events){this.adjustments=adjustments;this.pending=pending;this.gateway=gateway;this.auth=auth;this.methods=methods;this.transactions=transactions;this.events=events;}
    @Transactional public Prepared prepare(long id,String country){
        var adjustment=adjustments.locked(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(adjustment.getMemberId()!=auth.getCurrentUser().getMemberId())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(!gateway.configured())throw new IllegalArgumentException("決済サービスは現在利用できません。サポートにお問い合わせください。");
        if(!"CHARGE".equals(adjustment.getKind()))throw new IllegalArgumentException("追加請求を選択してください。");
        if("PAYMENT_PENDING".equals(adjustment.getState())){var payment=pending.find(adjustment.getActivePaymentId()).orElseThrow(()->new IllegalArgumentException("前回の決済結果を確認してください。重複決済は開始しません。"));return prepared(payment);}
        if(!"PENDING".equals(adjustment.getState()))throw new IllegalArgumentException("決済済みまたは取り消された請求です。");
        String paymentId="adjustment"+UUID.randomUUID().toString().replace("-","");
        var item=new PendingPaymentStore.PendingItem(-id,"ADJUSTMENT-"+id,"追加決済 #"+id,null,null,adjustment.getAmount(),1,adjustment.getAmount(),Map.of(),0,0,adjustment.getAmount(),adjustment.getCurrency());
        var payment=new PendingPaymentStore.PendingPayment(paymentId,adjustment.getMemberId(),0,"追加決済 #"+id,adjustment.getAmount(),adjustment.getCurrency(),country,List.of(item),0,0,0,0,null,id);
        pending.save(payment);adjustment.startPayment(paymentId);return prepared(payment);
    }
    private Prepared prepared(PendingPaymentStore.PendingPayment payment){return new Prepared(payment.paymentId(),payment.totalAmount(),payment.currency(),gateway.configured(),gateway.testSimulationEnabled(),methods.forCountry(payment.countryCode()));}
    @Transactional public void result(PendingPaymentStore.PendingPayment payment,EximbayGateway.Result result,boolean test){
        var adjustment=adjustments.locked(payment.adjustmentId()).orElseThrow();
        if(!"CHARGE".equals(adjustment.getKind())||!"PAYMENT_PENDING".equals(adjustment.getState())||!Objects.equals(payment.paymentId(),adjustment.getActivePaymentId())||payment.memberId()!=adjustment.getMemberId()||payment.totalAmount()!=adjustment.getAmount()||result.amount()!=adjustment.getAmount()||!adjustment.getCurrency().equalsIgnoreCase(result.currency()))throw new IllegalArgumentException("追加請求と決済承認の情報が一致しません。");
        if(result.state()==EximbayGateway.PaymentState.PAID){
            transactions.save(new PaymentTransaction(payment.paymentId(),payment.memberId(),result.amount(),result.currency(),test?"TEST_PAID":"PAID"));
            if(!test){adjustment.complete("PG:"+payment.paymentId(),"PG_VERIFIED");events.save(new Event(adjustment.getWarehouseOrderId(),"SETTLEMENT_PG","追加決済 #"+adjustment.getId()+" / "+payment.paymentId(),"PG_VERIFIED"));}else adjustment.resetPayment();
        }else adjustment.resetPayment();pending.delete(payment.paymentId());
    }
}
