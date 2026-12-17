package com.zik00.shop.service.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

class DiscoverySafetyTest {
    @Test void detectsCountryAndRejectsLookalikeHosts() {
        assertEquals("JP",ShopRegion.of("https://www.qoo10.jp/item/123").country());
        assertEquals("KR",ShopRegion.of("https://www.musinsa.com/products/123").country());
        assertThrows(IllegalArgumentException.class,()->ShopRegion.of("https://qoo10.jp.attacker.example/item"));
        assertThrows(IllegalArgumentException.class,()->ShopRegion.of("https://qoo10.jp@attacker.example/item"));
        assertThrows(IllegalArgumentException.class,()->ShopRegion.of("file:///etc/passwd"));
    }
    @Test void manualEntryRequiresAFailedImportAndIsSessionBound() {
        var gate=new ManualImportGate();var session=new MockHttpSession();
        assertThrows(IllegalArgumentException.class,()->gate.require(session,"arbitrary"));
        String token=gate.grant(session,"https://www.musinsa.com/products/123");
        assertEquals("https://www.musinsa.com/products/123",gate.require(session,token).url());
        assertThrows(IllegalArgumentException.class,()->gate.require(new MockHttpSession(),token));
        gate.clear(session);
        assertThrows(IllegalArgumentException.class,()->gate.require(session,token));
    }
    @Test void parsesJapaneseBudgetAndKnownTermsWithoutAi() {
        var parsed=LocalQueryParser.parse("韓国の白いバッグ 5,000円以内");
        assertEquals(5000L,parsed.budgetJpy());
        assertTrue(parsed.terms().contains("화이트"));assertTrue(parsed.terms().contains("가방"));
    }
    @Test void imageFeaturesAreLocalAndInvalidImagesAreRejected() throws Exception {
        var image=new BufferedImage(20,20,BufferedImage.TYPE_INT_RGB);
        var buffer=new ByteArrayOutputStream();ImageIO.write(image,"png",buffer);
        var signature=LocalImageFeatures.signature(buffer.toByteArray());
        assertEquals(1,LocalImageFeatures.similarity(signature,signature),.0001);
        assertThrows(IllegalArgumentException.class,()->LocalImageFeatures.signature("not an image".getBytes()));
    }
    @Test void internalTargetsAreRejected() {
        for(String url:java.util.List.of("http://127.0.0.1/","http://169.254.169.254/","http://10.1.2.3/","http://[::1]/","http://localhost:8080/"))
            assertThrows(IllegalArgumentException.class,()->com.zik00.shop.service.security.SafeWebReader.validate(url));
    }
}
