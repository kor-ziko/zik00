package com.zik00.shop.service.discovery;
import jakarta.servlet.http.HttpSession;
import java.time.*;
import java.util.UUID;
import org.springframework.stereotype.Component;
@Component
public class ManualImportGate {
    private static final String KEY="koreafind.manual-permit";
    public record Permit(String token,String url,Instant expiresAt) implements java.io.Serializable{}
    public String grant(HttpSession session,String url){var permit=new Permit(UUID.randomUUID().toString(),url,Instant.now().plusSeconds(1200));session.setAttribute(KEY,permit);return permit.token();}
    public Permit require(HttpSession session,String token){var value=session.getAttribute(KEY);if(!(value instanceof Permit permit)||!permit.token().equals(token)||permit.expiresAt().isBefore(Instant.now()))throw new IllegalArgumentException("URLの自動読み込みを先にお試しください。直接入力は取得失敗時のみ利用できます。");return permit;}
    public void clear(HttpSession session){session.removeAttribute(KEY);}
}
