package com.zik00.shop.service.payment;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Adjustment;
import com.zik00.shop.domain.User;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class AdjustmentPaymentServiceTest {
    final AdjustmentRepository repository=mock(AdjustmentRepository.class);
    final PendingPaymentStore pending=mock(PendingPaymentStore.class);
    final AuthenticatedUserService auth=mock(AuthenticatedUserService.class);
    final AdjustmentPaymentService service=new AdjustmentPaymentService(repository,pending,mock(EximbayGateway.class),auth,mock(CountryPaymentMethods.class),mock(PaymentTransactionRepository.class),mock(FulfillmentEventRepository.class));
    PendingPaymentStore.PendingPayment payment(long amount){return new PendingPaymentStore.PendingPayment("charge-test",7,0,"추가 결제",amount,"JPY","JP",List.of(),0,0,0,0,null,1L);}
    @Test void anotherMembersChargeCannotBePaid(){var a=new Adjustment(1,7,"CHARGE","PRODUCT_PRICE","JPY",1000,"차액");when(repository.locked(1)).thenReturn(Optional.of(a));var user=mock(User.class);when(user.getMemberId()).thenReturn(8L);when(auth.getCurrentUser()).thenReturn(user);assertThatThrownBy(()->service.prepare(1,"JP")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);verify(pending,never()).save(any());}
    @Test void testPaymentDoesNotSettleAnActualCharge(){var a=new Adjustment(1,7,"CHARGE","PRODUCT_PRICE","JPY",1000,"차액");a.startPayment("charge-test");when(repository.locked(1)).thenReturn(Optional.of(a));service.result(payment(1000),new EximbayGateway.Result("charge-test",1000,"JPY",EximbayGateway.PaymentState.PAID,""),true);assertThat(a.getState()).isEqualTo("PENDING");}
    @Test void verifiedPaymentMustMatchTheCharge(){var a=new Adjustment(1,7,"CHARGE","PRODUCT_PRICE","JPY",1000,"차액");a.startPayment("charge-test");when(repository.locked(1)).thenReturn(Optional.of(a));assertThatThrownBy(()->service.result(payment(1000),new EximbayGateway.Result("charge-test",1,"JPY",EximbayGateway.PaymentState.PAID,""),false)).isInstanceOf(IllegalArgumentException.class);assertThat(a.getState()).isEqualTo("PAYMENT_PENDING");}
    @Test void actualVerifiedPaymentSettlesTheCharge(){var a=new Adjustment(1,7,"CHARGE","PRODUCT_PRICE","JPY",1000,"차액");a.startPayment("charge-test");when(repository.locked(1)).thenReturn(Optional.of(a));service.result(payment(1000),new EximbayGateway.Result("charge-test",1000,"JPY",EximbayGateway.PaymentState.PAID,""),false);assertThat(a.getState()).isEqualTo("PAID");assertThat(a.getEvidence()).isEqualTo("PG:charge-test");}
}
