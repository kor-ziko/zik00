package com.zik00.shop.service.discovery;

import com.zik00.shop.ShopApplication;
import com.zik00.shop.domain.search.DiscoveryProduct;
import com.zik00.shop.dto.product.ProductDetailResponse;
import com.zik00.shop.dto.product.url.ProductUrlResolveResponse;
import com.zik00.shop.repository.search.DiscoveryProductRepository;
import com.zik00.shop.repository.search.SearchHistoryRepository;
import com.zik00.shop.service.integrations.*;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.url.ProductUrlImportService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import com.zik00.shop.service.security.SafeWebReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Actual MVC/security/session pipeline; catalog/vendor doubles prevent live writes or paid calls. */
@SpringBootTest(classes=ShopApplication.class,properties={
 "shop.frontend.base-url=https://client.zikmarket.com", "shop.admin.base-url=https://admin.zikmarket.com",
 "shop.web.allowed-origin-patterns=http://127.0.0.1:5174,http://localhost:5174",
 "spring.security.oauth2.client.registration.google.redirect-uri=https://client.zikmarket.com/login/oauth2/code/google",
 "spring.security.oauth2.client.registration.kakao.redirect-uri=https://client.zikmarket.com/login/oauth2/code/kakao",
 "spring.security.oauth2.client.registration.naver.redirect-uri=https://client.zikmarket.com/login/oauth2/code/naver"
})
@AutoConfigureMockMvc
@org.springframework.transaction.annotation.Transactional
class DiscoveryHttpIntegrationTest {
 static final String ORIGIN="https://client.zikmarket.com";
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;
 @MockitoBean DiscoveryProductRepository products;
 @Autowired SearchHistoryRepository histories;
 @org.springframework.test.context.bean.override.mockito.MockitoSpyBean com.zik00.shop.repository.wishlist.WishlistRepository wishlist;
 @Autowired com.zik00.shop.repository.UserRepository users;
 @Autowired com.zik00.shop.service.auth.JwtService jwt;
 @MockitoBean com.zik00.shop.service.auth.RedisRefreshTokenStore refreshTokens;
 @MockitoBean ProductUrlImportService importer;
 @MockitoBean ProductDetailService details;
 @MockitoBean AiProductAnalysis ai;
 @MockitoBean LiveProductSearch live;
 @MockitoBean SafeWebReader web;
 @MockitoBean LandedPriceService pricing;
 ProductDetailResponse detail;
 byte[] png;
 @BeforeEach void setup()throws Exception{
  var out=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(12,12,BufferedImage.TYPE_INT_RGB),"png",out);png=out.toByteArray();
  detail=new ProductDetailResponse("HTTP-BAG","https://www.musinsa.com/products/123","화이트 가방","가방",10000,null,"https://www.musinsa.com/image.png",List.of("https://www.musinsa.com/image.png"),"Test","테스트","KRW",0,true,null,null,0,List.of(),List.of(),List.of());
  var product=new DiscoveryProduct(detail.id(),null,"KR","MUSINSA",mapper.writeValueAsString(detail),false,LocalImageFeatures.signature(png));
  when(products.findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc("KR")).thenReturn(List.of(product));
  var savedProducts=new HashMap<String,DiscoveryProduct>();savedProducts.put(detail.id(),product);
  when(products.save(any())).thenAnswer(i->{DiscoveryProduct saved=i.getArgument(0);savedProducts.put(saved.getId(),saved);return saved;});
  when(products.findById(anyString())).thenAnswer(i->Optional.ofNullable(savedProducts.get(i.getArgument(0))));
  when(details.findById(detail.id())).thenReturn(Optional.of(detail));
  when(importer.resolve(anyString())).thenReturn(new ProductUrlResolveResponse(detail.id()));
  when(web.read(anyString(),anyInt(),anyString())).thenReturn(png);
  when(pricing.estimate(any())).thenThrow(new IllegalArgumentException("no network in this test"));
  when(ai.analyze(anyString(),any())).thenReturn(new AiProductAnalysis.Analysis(null,"LOCAL","AI 미설정"));
  when(live.search(anyString(),anyString())).thenReturn(new LiveProductSearch.Found(List.of(),"NOT_CONFIGURED"));
 }
 MvcResult csrf()throws Exception{return mvc.perform(get("/api/auth/csrf").header("Origin",ORIGIN)).andExpect(status().isOk()).andReturn();}
 org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postWithCsrf(String path,Object body)throws Exception{
  var csrf=csrf();var json=mapper.readTree(csrf.getResponse().getContentAsString());
  return post(path).header("Origin",ORIGIN).cookie(csrf.getResponse().getCookies()).header(json.path("headerName").asText(),json.path("token").asText()).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body));
 }
 @Test void productionOriginAndLocalOriginCanReadSearchWhileLookalikesCannot()throws Exception{
  mvc.perform(get("/api/discovery/search").param("q","가방").header("Origin",ORIGIN)).andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin",ORIGIN));
  mvc.perform(get("/api/discovery/capabilities").header("Origin","http://127.0.0.1:5174")).andExpect(status().isOk());
  mvc.perform(get("/api/discovery/capabilities").header("Origin","https://client.zikmarket.com.evil.test")).andExpect(status().isForbidden());
 }
 @Test void popularityUsesActualWishlistCountsAndKeepsCategoryFilter()throws Exception{
  var second=new ProductDetailResponse("HTTP-BAG-2",detail.sourceUrl(),"두번째 가방",detail.category(),10000,null,detail.image(),detail.images(),detail.brand(),detail.description(),detail.currency(),0,true,null,null,0,List.of(),List.of(),List.of());
  var firstEntity=new DiscoveryProduct(detail.id(),null,"KR","MUSINSA",mapper.writeValueAsString(detail),false,null);
  var secondEntity=new DiscoveryProduct(second.id(),null,"KR","MUSINSA",mapper.writeValueAsString(second),false,null);
  when(products.findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc("KR")).thenReturn(List.of(firstEntity,secondEntity));
  doReturn(java.util.Collections.singletonList(new Object[]{second.id(),4L})).when(wishlist).popularity(anyCollection());
  mvc.perform(get("/api/discovery/search").param("q","가방").param("sort","POPULAR").header("Origin",ORIGIN))
    .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].product.id").value(second.id()));
  mvc.perform(get("/api/discovery/search").param("q","가방").param("category","신발").param("sort","POPULAR").header("Origin",ORIGIN))
    .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
 }
 @Test void publicLoginProviderStatusNeverContainsCredentials()throws Exception{
  mvc.perform(get("/api/auth/providers").header("Origin",ORIGIN)).andExpect(status().isOk())
    .andExpect(jsonPath("$[0].id").value("google")).andExpect(jsonPath("$[0].available").isBoolean())
    .andExpect(jsonPath("$[0].clientId").doesNotExist()).andExpect(jsonPath("$[0].clientSecret").doesNotExist());
 }
 @Test void allowedOriginDoesNotBypassCsrfForUrlSearch()throws Exception{
  mvc.perform(post("/api/discovery/resolve").header("Origin",ORIGIN).contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"https://www.musinsa.com/products/123\"}")).andExpect(status().isForbidden());
  verifyNoInteractions(importer);
 }
 @Test void urlImportReturnsTheProductWithRealCsrfValidation()throws Exception{
  mvc.perform(postWithCsrf("/api/discovery/resolve",Map.of("url",detail.sourceUrl()))).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.country").value("KR")).andExpect(jsonPath("$.item.product.id").value(detail.id())).andExpect(jsonPath("$.fallbackToken").isEmpty());
 }
 @Test void failedUrlImportReturnsASessionBoundManualPermit()throws Exception{
  when(importer.resolve(anyString())).thenThrow(new IllegalArgumentException("upstream SECRET must not escape"));
  var response=mvc.perform(postWithCsrf("/api/discovery/resolve",Map.of("url",detail.sourceUrl()))).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.fallbackToken").isNotEmpty()).andReturn();
  assertThat(response.getResponse().getContentAsString()).doesNotContain("SECRET");
 }
 @Test void japaneseKeywordMatchesSavedKoreanProductWithoutPaidProviders()throws Exception{
  mvc.perform(get("/api/discovery/search").header("Origin",ORIGIN).param("q","韓国の白いバッグ")).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].product.id").value(detail.id())).andExpect(jsonPath("$.analysisMode").value("LOCAL")).andExpect(jsonPath("$.searchStatus").value("NOT_CONFIGURED"));
 }
 @Test void imageSearchUsesMultipartCsrfAndLocalSignatureFallback()throws Exception{
  var result=csrf();var token=mapper.readTree(result.getResponse().getContentAsString());
  mvc.perform(multipart("/api/discovery/image-search").file(new MockMultipartFile("image","fixture.png","image/png",png)).header("Origin",ORIGIN).cookie(result.getResponse().getCookies()).header(token.path("headerName").asText(),token.path("token").asText())).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].product.id").value(detail.id()));
 }
 @Test void invalidImagesAreRejectedBeforeAnyAiRequest()throws Exception{
  var result=csrf();var token=mapper.readTree(result.getResponse().getContentAsString());
  mvc.perform(multipart("/api/discovery/image-search").file(new MockMultipartFile("image","fixture.png","image/png",new byte[]{1,2,3})).header("Origin",ORIGIN).cookie(result.getResponse().getCookies()).header(token.path("headerName").asText(),token.path("token").asText())).andExpect(status().isBadRequest());verifyNoInteractions(ai);
 }
 @Test void publicSearchDoesNotMakePrivateRoutesPublic()throws Exception{
  for(String path:List.of("/api/discovery/history","/api/mypage/orders","/api/admin/agency-management/order-products"))mvc.perform(get(path).header("Origin",ORIGIN)).andExpect(status().isUnauthorized());
 }
 @Test void oauthStartUsesTheProductionCallbackWithoutLoggingIntoTheProvider()throws Exception{
  for(String provider:List.of("google","kakao")){
   var result=mvc.perform(get("/oauth2/authorization/"+provider)).andExpect(status().is3xxRedirection()).andReturn();
   var uri=java.net.URI.create(result.getResponse().getRedirectedUrl());
   var callback=Arrays.stream(uri.getRawQuery().split("&")).filter(q->q.startsWith("redirect_uri=")).map(q->java.net.URLDecoder.decode(q.substring(13),java.nio.charset.StandardCharsets.UTF_8)).findFirst().orElseThrow();
   assertThat(callback).isEqualTo(ORIGIN+"/login/oauth2/code/"+provider);
  }
 }
 String testMember(){
  var user=new com.zik00.shop.domain.User("HTTP 테스트",java.time.LocalDate.of(1990,1,1),"M","HTTP 테스트","03-0000-0000","http-"+UUID.randomUUID(),0,0,"090-0000-0000","http-test@example.test",0,java.time.LocalDate.now(),"일반회원",false);
  users.saveAndFlush(user);return jwt.issue(user.getAccessId()).accessToken();
 }
 @Test void authenticatedCustomerCannotUseAdminApisEvenWithValidCsrf()throws Exception{
  String token=testMember();
  mvc.perform(get("/api/cart").header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isOk());
  for(String path:List.of("/api/admin/agency-management/order-products","/api/admin/settings-management/integrations","/api/admin/settings-management/country-services/JP"))
   mvc.perform(get(path).header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
  mvc.perform(postWithCsrf("/api/admin/settings-management/country-services/tax-estimate",Map.of()).header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
 }
 @Test void authenticatedMemberCanSaveReplayDeleteHistoryAndUseWishlistAndCart()throws Exception{
  String token=testMember();
  mvc.perform(get("/api/discovery/search").header("Origin",ORIGIN).header("Authorization","Bearer "+token).param("q","화이트 가방")).andExpect(status().isOk());
  var response=mvc.perform(get("/api/discovery/history").header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andReturn();
  var history=mapper.readTree(response.getResponse().getContentAsString());assertThat(history.size()).isEqualTo(1);long id=history.get(0).path("id").asLong();
  mvc.perform(postWithCsrf("/api/discovery/history/"+id+"/replay",Map.of()).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].product.id").value(detail.id()));
  var wishlist=Map.of("productId",detail.id(),"productName",detail.name(),"brand",detail.brand(),"imageUrl",detail.image(),"price",detail.price(),"currency","KRW","sourceUrl",detail.sourceUrl());
  mvc.perform(postWithCsrf("/api/wishlist",wishlist).header("Authorization","Bearer "+token)).andExpect(status().isCreated());
  mvc.perform(get("/api/wishlist").header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$[0].productId").value(detail.id()));
  var cart=new LinkedHashMap<String,Object>(wishlist);cart.remove("price");cart.put("unitPrice",1);cart.put("quantity",2);cart.put("selectedOptions",Map.of());
  mvc.perform(postWithCsrf("/api/cart",cart).header("Authorization","Bearer "+token)).andExpect(status().isCreated()).andExpect(jsonPath("$.unitPrice").value(10000)).andExpect(jsonPath("$.quantity").value(2));
  mvc.perform(get("/api/cart").header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].unitPrice").value(10000));
  var csrf=csrf();var data=mapper.readTree(csrf.getResponse().getContentAsString());
  mvc.perform(delete("/api/discovery/history/"+id).header("Origin",ORIGIN).header("Authorization","Bearer "+token).cookie(csrf.getResponse().getCookies()).header(data.path("headerName").asText(),data.path("token").asText())).andExpect(status().isOk());
  mvc.perform(get("/api/discovery/history").header("Origin",ORIGIN).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(content().json("[]"));
 }
 @Test void onlyTheSameAuthenticatedMemberAndSessionCanUseTheFailedImportForm()throws Exception{
  String token=testMember();when(importer.resolve(anyString())).thenThrow(new IllegalArgumentException("fixture failure"));
  var failed=mvc.perform(postWithCsrf("/api/discovery/resolve",Map.of("url",detail.sourceUrl())).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andReturn();
  var session=(org.springframework.mock.web.MockHttpSession)failed.getRequest().getSession(false);String permit=mapper.readTree(failed.getResponse().getContentAsString()).path("fallbackToken").asText();
  var form=Map.of("token",permit,"name","직접 입력한 화이트 가방","price",12000,"quantity",1,"options","화이트","images",List.of("data:image/png;base64,"+Base64.getEncoder().encodeToString(png)));
  mvc.perform(postWithCsrf("/api/discovery/manual",form).header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
  var saved=mvc.perform(postWithCsrf("/api/discovery/manual",form).session(session).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.manual").value(true)).andReturn();
  String productId=mapper.readTree(saved.getResponse().getContentAsString()).path("product").path("id").asText();
  mvc.perform(get("/api/discovery/products/"+productId).header("Origin",ORIGIN).header("Authorization","Bearer "+testMember())).andExpect(status().isNotFound());
  mvc.perform(postWithCsrf("/api/discovery/manual",form).session(session).header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
 }
}
