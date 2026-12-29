package com.example.dynamic_durvey.security;

import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
/**
* JWT 工具類別（JJWT 0.13.0）： 單機開發階段於記憶體產生 HS256 金鑰；重啟後既有 Token 會失效。
*/
@Component
public class JwtUtil {
	private final SecretKey SECRET_KEY = Jwts.SIG.HS256.key().build();
	private final long EXPIRATION_TIME = 86400000L; // 24 小時（毫秒）
	// 根據帳號簽發 JWT（以同一 now 計算 iat 與 exp）
	public String generateToken(String account, int version) {
		Date now = new Date();
		return Jwts.builder().subject(account).claim("version",version).issuedAt(now).expiration(new Date(now.getTime() + EXPIRATION_TIME))
				.signWith(SECRET_KEY).compact();
	}
	// 驗證簽章與效期後解析帳號（sub）
	public Claims verifiedClaims(String token) {
		Claims claims = Jwts.parser().verifyWith(SECRET_KEY).build().parseSignedClaims(token).getPayload();
		return claims;
	}
	// 驗證 Token 格式、簽章與效期
	public boolean validateToken(String token) {
		try {
			Jwts.parser().verifyWith(SECRET_KEY).build().parseSignedClaims(token);
			return true;
		} catch (Exception e) {
			return false;
		}
	}
}
