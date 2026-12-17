package com.zik00.shop.service.marketplace;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import tools.jackson.databind.ObjectMapper;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class MarketplaceSettingsRetirementTest {
 @Test void legacyFeeValuesAreNotExposedButCurrentInspectionAndKoreanCostsRemain(){
  var repository=mock(SettingEntryRepository.class);
  var entity=new SettingEntry("MARKETPLACE","marketplace","한국 구매대행",null,"{\"estimatedJapanShippingJpy\":\"850\",\"remittanceFee\":\"250\",\"manualPurchaseFee\":\"300\",\"standardInspectionFee\":\"100\",\"koreaShippingKrw\":\"3000\"}",0,true);
  org.springframework.test.util.ReflectionTestUtils.setField(entity,"id",1L);
  when(repository.findByTypeOrderByDisplayOrderAscIdAsc("MARKETPLACE")).thenReturn(List.of(entity));
  var fields=new SettingEntryService(repository,new ObjectMapper()).findAll("MARKETPLACE").getFirst().fields();
  assertThat(fields).doesNotContainKeys("estimatedJapanShippingJpy","remittanceFee","manualPurchaseFee").containsEntry("standardInspectionFee","100").containsEntry("koreaShippingKrw","3000");
 }
}
