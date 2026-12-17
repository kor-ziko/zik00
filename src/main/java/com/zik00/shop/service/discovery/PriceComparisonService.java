package com.zik00.shop.service.discovery;
import com.zik00.shop.domain.search.ComparisonReview;
import com.zik00.shop.repository.search.ComparisonReviewRepository;
import com.zik00.shop.dto.product.ProductDetailResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class PriceComparisonService {
 public record Selection(@NotBlank @Size(max=80)String koreanProductId,@NotBlank @Size(max=80)String japaneseProductId,@Min(1) @Max(10)int quantity,@NotNull @Size(max=10)Map<@Size(max=100)String,@Size(max=200)String> koreanOptions,@NotNull @Size(max=10)Map<@Size(max=100)String,@Size(max=200)String> japaneseOptions){}
 public record Costs(@Min(0) @Max(100000000)long koreanDomesticJpy,@Min(0) @Max(100000000)long agencyJpy,@Min(0) @Max(100000000)long internationalJpy,@Min(0) @Max(100000000)long taxJpy,@Min(0) @Max(100000000)long otherJpy,@Min(0) @Max(100000000)long koreanDiscountJpy,@Min(0) @Max(100000000)long japaneseShippingJpy,@Min(0) @Max(100000000)long japaneseDiscountJpy){}
 public record Review(@Valid @NotNull Selection selection,@Valid @NotNull Costs costs,@NotBlank @Size(min=10,max=1500)String evidence,@NotNull Instant expiresAt,boolean identicalProductAndOptionsConfirmed){}
 public record Breakdown(long productJpy,Long domesticShippingJpy,Long agencyJpy,Long internationalJpy,Long taxJpy,Long otherJpy,Long discountJpy,Long totalJpy){}
 public record Comparison(Breakdown korea,Breakdown japan,String identity,List<String> missing,Long savingsJpy,BigDecimal savingsPercent,BigDecimal exchangeRate,Instant calculatedAt,Instant evidenceExpiresAt,List<String> sources,String note){}
 private final DiscoveryService discovery;private final ComparisonReviewRepository reviews;private final ObjectMapper mapper;
 public PriceComparisonService(DiscoveryService discovery,ComparisonReviewRepository reviews,ObjectMapper mapper){this.discovery=discovery;this.reviews=reviews;this.mapper=mapper;}
 @Transactional(readOnly=true) public Comparison compare(Selection input){
  var left=discovery.product(input.koreanProductId());var right=discovery.product(input.japaneseProductId());validateCountries(left,right);long jpProduct=Math.multiplyExact(unit(right.product(),input.japaneseOptions()),input.quantity());unit(left.product(),input.koreanOptions());
  var quote=discovery.quote(input.koreanProductId(),input.quantity(),input.koreanOptions()).quote();if(quote==null)throw new IllegalArgumentException("환율·국제배송비 설정을 먼저 확인해 주세요. / 為替・国際送料の設定を確認してください。");
  String key=fingerprint(left.product(),right.product(),input,quote.exchangeRate(),quote.agencyFeeJpy());var review=reviews.findById(key).filter(r->r.getExpiresAt().isAfter(Instant.now())).orElse(null);
  if(review!=null){var costs=mapper.readValue(review.getCostsJson(),Costs.class);var kr=breakdown(quote.productJpy(),costs.koreanDomesticJpy(),costs.agencyJpy(),costs.internationalJpy(),costs.taxJpy(),costs.otherJpy(),costs.koreanDiscountJpy());var jp=breakdown(jpProduct,costs.japaneseShippingJpy(),0,0,0,0,costs.japaneseDiscountJpy());long savings=jp.totalJpy()-kr.totalJpy();BigDecimal percent=jp.totalJpy()>0?BigDecimal.valueOf(savings).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(jp.totalJpy()),1,RoundingMode.HALF_UP):null;
   return new Comparison(kr,jp,"STAFF_VERIFIED",List.of(),savings,percent,quote.exchangeRate(),Instant.now(),review.getExpiresAt(),List.of(left.product().sourceUrl(),right.product().sourceUrl()),"동일 상품·옵션과 비용 근거를 확인한 비교 견적입니다. 통관·실측·판매처 가격 변경 시 실제 금액은 달라질 수 있습니다. / 同一商品・オプションと費用を確認した比較見積もりです。通関・実測・価格変更で変動します。");
  }
  var missing=new ArrayList<>(List.of("IDENTITY_AND_OPTIONS_REVIEW","KOREAN_TAX_AND_OTHER_COSTS","APPLICABLE_DISCOUNTS"));Long jpShipping=right.product().domesticShippingFeeEstimated()?null:right.product().domesticShippingFee();if(jpShipping==null)missing.add("JAPANESE_SHIPPING");if(left.product().domesticShippingFeeEstimated())missing.add("KOREAN_DOMESTIC_SHIPPING");
  return new Comparison(new Breakdown(quote.productJpy(),quote.localShippingJpy(),quote.agencyFeeJpy(),quote.internationalShippingJpy(),null,null,null,null),new Breakdown(jpProduct,jpShipping,0L,0L,0L,0L,null,null),DiscoveryService.sameIdentity(left.product(),right.product())?"GTIN_MATCH_OPTIONS_UNVERIFIED":"UNVERIFIED",List.copyOf(missing),null,null,quote.exchangeRate(),Instant.now(),null,List.of(left.product().sourceUrl(),right.product().sourceUrl()),"미확인 비용·할인이 있어 최종 총액과 절약 금액을 표시하지 않습니다. / 未確認の費用・割引があるため総額・節約額は表示しません。");
 }
 @Transactional public Comparison review(Review input,String reviewer){
  if(!input.identicalProductAndOptionsConfirmed())throw new IllegalArgumentException("동일 상품·옵션·수량과 비용 출처를 확인해 주세요.");if(input.expiresAt().isBefore(Instant.now())||input.expiresAt().isAfter(Instant.now().plusSeconds(86400)))throw new IllegalArgumentException("비교 근거 유효기간은 현재부터 최대 24시간입니다.");
  var s=input.selection();var left=discovery.product(s.koreanProductId());var right=discovery.product(s.japaneseProductId());validateCountries(left,right);unit(left.product(),s.koreanOptions());long jp=Math.multiplyExact(unit(right.product(),s.japaneseOptions()),s.quantity());var quote=discovery.quote(s.koreanProductId(),s.quantity(),s.koreanOptions()).quote();if(quote==null)throw new IllegalArgumentException("환율·배송비 설정이 필요합니다.");var c=input.costs();breakdown(quote.productJpy(),c.koreanDomesticJpy(),c.agencyJpy(),c.internationalJpy(),c.taxJpy(),c.otherJpy(),c.koreanDiscountJpy());breakdown(jp,c.japaneseShippingJpy(),0,0,0,0,c.japaneseDiscountJpy());
  String key=fingerprint(left.product(),right.product(),s,quote.exchangeRate(),quote.agencyFeeJpy());var record=reviews.findById(key).orElseGet(()->new ComparisonReview(key));record.record(mapper.writeValueAsString(c),input.evidence().strip(),reviewer,input.expiresAt());reviews.saveAndFlush(record);return compare(s);
 }
 private static void validateCountries(DiscoveryService.View left,DiscoveryService.View right){if(!left.country().equals("KR")||!right.country().equals("JP"))throw new IllegalArgumentException("한국 상품과 일본 상품을 선택해 주세요. / 韓国商品と日本商品を選んでください。");}
 static long unit(ProductDetailResponse detail,Map<String,String> options){
  var chosen=options==null?Map.<String,String>of():options;var expected=detail.options()==null?List.<com.zik00.shop.dto.product.ProductOptionResponse>of():detail.options();
  if(chosen.size()!=expected.size()||expected.stream().anyMatch(o->!o.values().contains(chosen.get(o.optionType()))))throw new IllegalArgumentException("양쪽 상품의 옵션을 모두 선택해 주세요. / 両商品のオプションを選んでください。");
  if(detail.variants()!=null&&!detail.variants().isEmpty())return detail.variants().stream().filter(v->v.available()&&v.attributes().equals(chosen)&&v.price()!=null&&v.price()>0).findFirst().orElseThrow(()->new IllegalArgumentException("선택 옵션의 구매 가능한 가격이 없습니다.")).price();return detail.price();
 }
 private String fingerprint(ProductDetailResponse left,ProductDetailResponse right,Selection input,BigDecimal rate,long agencyFee){try{String value=mapper.writeValueAsString(left)+mapper.writeValueAsString(right)+input.quantity()+mapper.writeValueAsString(new TreeMap<>(input.koreanOptions()))+mapper.writeValueAsString(new TreeMap<>(input.japaneseOptions()))+rate.toPlainString()+":"+agencyFee;return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 static Breakdown breakdown(long product,long domestic,long agency,long international,long tax,long other,long discount){long total=product;for(long value:List.of(domestic,agency,international,tax,other)){if(value<0||value>100000000)throw new IllegalArgumentException("비용 범위를 확인해 주세요.");total=Math.addExact(total,value);}if(discount<0||discount>total)throw new IllegalArgumentException("할인은 총액을 초과할 수 없습니다.");return new Breakdown(product,domestic,agency,international,tax,other,discount,total-discount);}
}
