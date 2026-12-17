package com.zik00.shop.service.discovery;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.search.SearchHistory;
import com.zik00.shop.repository.search.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import com.zik00.shop.service.product.url.ProductUrlImportService;
import com.zik00.shop.service.security.SafeWebReader;
import com.zik00.shop.service.integrations.*;
import java.util.*;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ImageSearchReplayTest {
 @Test void semanticImageHistoryRetainsAnActualQueryForReplay()throws Exception{
  var products=mock(DiscoveryProductRepository.class);var histories=mock(SearchHistoryRepository.class);var auth=mock(AuthenticatedUserService.class);var ai=mock(AiProductAnalysis.class);var live=mock(LiveProductSearch.class);var user=mock(User.class);when(user.getMemberId()).thenReturn(90200001L);when(auth.getCurrentUser()).thenReturn(user);
  when(products.findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc(anyString())).thenReturn(List.of());
  when(ai.analyze(anyString(),any())).thenReturn(new AiProductAnalysis.Analysis(new AiProductAnalysis.Intent("화이트 가방","Test","","white","가방","",null,.8),"OPENAI","test"));
  when(live.search(anyString(),anyString())).thenReturn(new LiveProductSearch.Found(List.of(),"LIVE"));
  var service=new DiscoveryService(products,histories,mock(ProductUrlImportService.class),mock(ProductDetailService.class),mock(LandedPriceService.class),auth,new ManualImportGate(),mock(JdbcTemplate.class),new ObjectMapper(),mock(SafeWebReader.class));ReflectionTestUtils.setField(service,"ai",ai);ReflectionTestUtils.setField(service,"live",live);
  var out=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(8,8,BufferedImage.TYPE_INT_RGB),"png",out);
  service.searchImage(out.toByteArray(),"");
  var saved=ArgumentCaptor.forClass(SearchHistory.class);verify(histories).save(saved.capture());assertThat(saved.getValue().getKind()).isEqualTo("IMAGE");assertThat(saved.getValue().getQueryText()).isEqualTo("화이트 가방");assertThat(saved.getValue().getImageSignature()).isNull();
  when(histories.findByIdAndOwnerId(1,90200001L)).thenReturn(Optional.of(saved.getValue()));clearInvocations(ai,live);
  var replay=service.replay(1);assertThat(replay.query()).isEqualTo("화이트 가방");verify(live).search("화이트 가방","KR");
 }
}
