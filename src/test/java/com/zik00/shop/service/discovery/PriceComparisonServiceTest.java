package com.zik00.shop.service.discovery;
import com.zik00.shop.domain.search.ComparisonReview;
import com.zik00.shop.dto.product.*;
import com.zik00.shop.repository.search.ComparisonReviewRepository;
import tools.jackson.databind.ObjectMapper;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class PriceComparisonServiceTest {
 final DiscoveryService discovery=mock(DiscoveryService.class);final ComparisonReviewRepository repository=mock(ComparisonReviewRepository.class);final Map<String,ComparisonReview> saved=new HashMap<>();final PriceComparisonService service=new PriceComparisonService(discovery,repository,new ObjectMapper());
 final PriceComparisonService.Selection selection=new PriceComparisonService.Selection("KR1","JP1",1,Map.of(),Map.of());
 final PriceComparisonService.Costs costs=new PriceComparisonService.Costs(100,50,300,80,20,50,200,100);
 ProductDetailResponse product(String id,String currency,long price){return new ProductDetailResponse(id,currency.equals("KRW")?"https://musinsa.com/products/1":"https://qoo10.jp/g/123","Bag","bag",price,null,"https://example.test/a.jpg",List.of(),"Brand","",currency,0,true,500,null,0,List.of(),List.of(),List.of());}
 DiscoveryService.View view(String id,String country,String currency,long price){return new DiscoveryService.View(product(id,currency,price),country,"SHOP",false,Instant.now(),"UNVERIFIED",country.equals("KR")?new DiscoveryService.Quote(1000,100,50,300,null,0,1450,false,new BigDecimal("0.1"),Instant.now(),"estimate"):null);}
 @BeforeEach void setup(){when(discovery.product("KR1")).thenReturn(view("KR1","KR","KRW",10000));when(discovery.product("JP1")).thenReturn(view("JP1","JP","JPY",2000));when(discovery.quote(eq("KR1"),anyInt(),anyMap())).thenReturn(view("KR1","KR","KRW",10000));when(repository.findById(anyString())).thenAnswer(i->Optional.ofNullable(saved.get(i.getArgument(0))));when(repository.saveAndFlush(any())).thenAnswer(i->{ComparisonReview r=i.getArgument(0);saved.put(r.getFingerprint(),r);return r;});}
 @Test void unverifiedProductsNeverShowSavingsOrFinalTotals(){var result=service.compare(selection);assertThat(result.savingsJpy()).isNull();assertThat(result.korea().totalJpy()).isNull();assertThat(result.japan().totalJpy()).isNull();assertThat(result.missing()).contains("IDENTITY_AND_OPTIONS_REVIEW","JAPANESE_SHIPPING");}
 @Test void verifiedCostsUseSameQuantityAndCalculateAllComponents(){var result=service.review(new PriceComparisonService.Review(selection,costs,"판매처 모델·색상·사이즈 및 배송/할인 증빙 확인",Instant.now().plusSeconds(3600),true),"admin");assertThat(result.korea().totalJpy()).isEqualTo(1500);assertThat(result.japan().totalJpy()).isEqualTo(2100);assertThat(result.savingsJpy()).isEqualTo(600);assertThat(result.identity()).isEqualTo("STAFF_VERIFIED");assertThat(result.missing()).isEmpty();}
 @Test void priceChangeAndDifferentQuantityInvalidatePriorReview(){service.review(new PriceComparisonService.Review(selection,costs,"판매처 동일 모델 및 전체 비용 확인",Instant.now().plusSeconds(3600),true),"admin");assertThat(service.compare(new PriceComparisonService.Selection("KR1","JP1",2,Map.of(),Map.of())).savingsJpy()).isNull();when(discovery.product("JP1")).thenReturn(view("JP1","JP","JPY",2100));assertThat(service.compare(selection).savingsJpy()).isNull();}
 @Test void expiredReviewsNeverShowSavings(){service.review(new PriceComparisonService.Review(selection,costs,"모델 옵션 가격 할인 세금 출처 확인",Instant.now().plusSeconds(3600),true),"admin");saved.values().forEach(r->r.record(r.getCostsJson(),"expired","admin",Instant.now().minusSeconds(1)));assertThat(service.compare(selection).savingsJpy()).isNull();}
 @Test void unknownOptionsAndExcessDiscountsAreRejected(){assertThatThrownBy(()->service.compare(new PriceComparisonService.Selection("KR1","JP1",1,Map.of("size","FAKE"),Map.of()))).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->PriceComparisonService.breakdown(100,0,0,0,0,0,101)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->service.review(new PriceComparisonService.Review(selection,costs,"모델 옵션 가격 할인 세금 출처 확인",Instant.now().plusSeconds(3600),false),"admin")).isInstanceOf(IllegalArgumentException.class);}
 @Test void productCodesNeedValidCheckDigitsAndCanonicalLength(){assertThat(ProductIdentity.gtin("4006381333931")).isEqualTo("04006381333931");assertThat(ProductIdentity.gtin("4006381333932")).isNull();assertThat(ProductIdentity.gtin("FAKE-GTIN")).isNull();}
 @Test void variantPriceAndAvailabilityMustMatchTheChosenOptions(){var p=product("V","KRW",1000);var detail=new ProductDetailResponse(p.id(),p.sourceUrl(),p.name(),p.category(),p.price(),null,p.image(),p.images(),p.brand(),p.description(),p.currency(),0,false,500,null,0,List.of(new ProductOptionResponse("size",List.of("M","L"))),List.of(new ProductVariantResponse("M",Map.of("size","M"),1200L,true),new ProductVariantResponse("L",Map.of("size","L"),1300L,false)),List.of());assertThat(PriceComparisonService.unit(detail,Map.of("size","M"))).isEqualTo(1200);assertThatThrownBy(()->PriceComparisonService.unit(detail,Map.of("size","L"))).isInstanceOf(IllegalArgumentException.class);}
}
