package com.zik00.shop.service.integrations;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class CountryServicePolicyIntegrationTest {
 @Autowired CountryServicePolicy policies;
 @Test void countriesSaveIndependentlyAndRejectStaleVersions(){
  var original=policies.get("US");var japan=policies.get("JP");var requested=new CountryServicePolicy.Profile("US","AFTERSHIP",Map.of("usps","usps"),"","","",true,original.version());var saved=policies.save(requested,true);
  assertThat(policies.get("US").trackingProvider()).isEqualTo("AFTERSHIP");assertThat(policies.get("JP")).isEqualTo(japan);assertThat(saved.version()).isEqualTo(original.version()+1);
  assertThatThrownBy(()->policies.save(requested,true)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
 }
 @Test void unknownCountryUnsafeCarrierAndUnconfirmedPolicyAreRejected(){
  assertThatThrownBy(()->policies.get("INVALID")).isInstanceOf(IllegalArgumentException.class);
  var original=policies.get("US");var requested=new CountryServicePolicy.Profile("US","AFTERSHIP",Map.of("usps","bad?key=secret"),"","","",false,original.version());assertThatThrownBy(()->policies.save(requested,true)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->policies.save(original,false)).isInstanceOf(IllegalArgumentException.class);
 }
}
