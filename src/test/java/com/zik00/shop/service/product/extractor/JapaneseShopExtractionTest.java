package com.zik00.shop.service.product.extractor;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class JapaneseShopExtractionTest {
 @Test void qoo10SelectorsReadNameAndYenPrice(){var doc=Jsoup.parse("<h1 id='goods_name'>韓国バッグ</h1><span id='goods_price'>¥5,980</span><meta property='og:image' content='https://example.test/bag.jpg'>","https://www.qoo10.jp/g/123");var result=new ShoppingMallProductExtractor().extract(doc,doc.location());assertThat(result.name()).isEqualTo("韓国バッグ");assertThat(result.price()).isEqualTo(5980);assertThat(result.currency()).isEqualTo("JPY");}
 @Test void amazonSelectorsReadCurrentPriceAndCurrency(){var doc=Jsoup.parse("<span id='productTitle'>Brand Shirt</span><div id='corePrice_feature_div'><span class='a-offscreen'>￥3,900</span></div><img id='landingImage' src='https://example.test/a.jpg'>","https://www.amazon.co.jp/dp/TEST123456");var result=new ShoppingMallProductExtractor().extract(doc,doc.location());assertThat(result.name()).isEqualTo("Brand Shirt");assertThat(result.price()).isEqualTo(3900);assertThat(result.currency()).isEqualTo("JPY");}
 @Test void rakutenSelectorsReadNameAndPrice(){var doc=Jsoup.parse("<span class='item_name'>バッグ</span><span class='price2'>2,980円</span>","https://item.rakuten.co.jp/shop/bag/");var result=new ShoppingMallProductExtractor().extract(doc,doc.location());assertThat(result.price()).isEqualTo(2980);assertThat(result.currency()).isEqualTo("JPY");}
}
