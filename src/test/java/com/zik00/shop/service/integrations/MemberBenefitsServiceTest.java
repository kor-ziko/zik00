package com.zik00.shop.service.integrations;
import com.zik00.shop.service.mypage.MemberBenefitsService;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.repository.*;
import com.zik00.shop.domain.*;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import com.zik00.admin.dto.settings_management.common.SettingEntryResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class MemberBenefitsServiceTest {
 @Test void onlyCompletedJpyOrdersCountAndRefundsReduceProgress(){
  var settings=mock(SettingEntryService.class);var purchases=mock(PurchaseRepository.class);var fulfillments=mock(PurchaseFulfillmentRepository.class);var auth=mock(AuthenticatedUserService.class);var jdbc=mock(JdbcTemplate.class);var user=mock(User.class);when(user.getMemberId()).thenReturn(1L);when(auth.getCurrentUser()).thenReturn(user);
  when(settings.findAll("MEMBER_GRADE")).thenReturn(List.of(new SettingEntryResponse(1L,"MEMBER_GRADE","basic","일반",null,Map.of("minimumPurchaseAmount","0","pointRate","0","discountRate","10"),0,true,null,null),new SettingEntryResponse(2L,"MEMBER_GRADE","silver","실버",null,Map.of("minimumPurchaseAmount","15000","pointRate","1","discountRate","15"),1,true,null,null)));
  var delivered=new Purchase(1,1,"ORDER1","상품1",1,10000,"배송완료",java.time.LocalDate.now());var pending=new Purchase(2,1,"ORDER2","상품2",1,10000,"국제 배송중",java.time.LocalDate.now());var krw=new Purchase(3,1,"ORDER3","상품3",1,100000,"배송완료",java.time.LocalDate.now());when(purchases.findUserPurchases(1)).thenReturn(List.of(delivered,pending,krw));var jpy=mock(PurchaseFulfillment.class);when(jpy.getPaymentCurrency()).thenReturn("JPY");var won=mock(PurchaseFulfillment.class);when(won.getPaymentCurrency()).thenReturn("KRW");when(fulfillments.findById(1L)).thenReturn(Optional.of(jpy));when(fulfillments.findById(3L)).thenReturn(Optional.of(won));when(jdbc.queryForObject(anyString(),eq(Long.class),eq(1L))).thenReturn(2000L);
  var service=new MemberBenefitsService(settings,purchases,fulfillments,auth,jdbc);var result=service.mine();assertThat(result.completedPurchaseJpy()).isEqualTo(8000);assertThat(result.remainingJpy()).isEqualTo(7000);assertThat(result.current().code()).isEqualTo("basic");assertThat(service.discountedAgencyFee(1000)).isEqualTo(900);
 }
}
