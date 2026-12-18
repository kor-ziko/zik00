package com.zik00.shop.service.security;

import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SafeWebReader {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    public byte[] read(String source, int maxBytes, String accept) {
        try {
            URI uri = validate(source);
            for (int hop = 0; hop < 4; hop++) {
                var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(12))
                        .header("User-Agent", "KoreaFind/1.0 (user-requested product lookup)")
                        .header("Accept", accept).header("Accept-Language", "ja,ko;q=0.9,en;q=0.7").GET().build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (var body = response.body()) {
                    if (Set.of(301,302,303,307,308).contains(response.statusCode())) {
                        URI next = uri.resolve(response.headers().firstValue("Location").orElseThrow());
                        if (uri.getScheme().equals("https") && !next.getScheme().equals("https")) throw new IllegalArgumentException();
                        uri = validate(next.toString()); continue;
                    }
                    if (response.statusCode() != 200) throw new ReadFailure(response.statusCode()==429?"SOURCE_RATE_LIMITED":response.statusCode()==401||response.statusCode()==403?"SOURCE_ACCESS_DENIED":"SOURCE_HTTP_ERROR");
                    byte[] bytes = body.readNBytes(maxBytes + 1);
                    if (bytes.length > maxBytes) throw new IllegalArgumentException();
                    return bytes;
                }
            }
        } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        catch (ReadFailure failure) { throw failure; }
        catch (Exception ignored) { }
        throw new IllegalArgumentException("商品ページを読み取れませんでした。 / 상품 페이지를 읽지 못했습니다.");
    }
    public static class ReadFailure extends IllegalArgumentException {
        public ReadFailure(String code){super(code);}
    }
    public static String failureCode(Throwable error){
        for(int depth=0;error!=null&&depth<10;depth++,error=error.getCause())if(error instanceof ReadFailure)return error.getMessage();
        return "PRODUCT_DATA_UNAVAILABLE";
    }
    public static URI validate(String source) {
        try {
            URI uri = URI.create(source == null ? "" : source.strip());
            if (!Set.of("http","https").contains(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getFragment() != null
                    || uri.getPort() != -1 && uri.getPort() != 80 && uri.getPort() != 443) throw new IllegalArgumentException();
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                byte[] b = address.getAddress(); int first = b[0] & 255;
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress()) throw new IllegalArgumentException();
                if (b.length == 4 && (first == 0 || first >= 224 || first == 100 && (b[1]&255)>=64 && (b[1]&255)<=127
                        || first == 198 && ((b[1]&255)==18 || (b[1]&255)==19))) throw new IllegalArgumentException();
                if (b.length == 16 && ((first&224)!=32 || first==32 && b[1]==2
                        || first==32 && b[1]==1 && b[2]==0 && b[3]==0)) throw new IllegalArgumentException();
            }
            return uri;
        } catch (Exception invalid) { throw new IllegalArgumentException("公開サイトのURLを入力してください。 / 공개 사이트 URL만 사용할 수 있습니다."); }
    }
}
