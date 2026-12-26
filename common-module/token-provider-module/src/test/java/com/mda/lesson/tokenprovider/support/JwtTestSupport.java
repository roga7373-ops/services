package com.mda.lesson.tokenprovider.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JwtTestSupport {

    private static final KeyPair KEY_PAIR = generateKeyPair();
    private static final String KEY_ID = "test-key";

    private JwtTestSupport() {
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static String jwksJson() {
        RSAPublicKey publicKey = (RSAPublicKey) KEY_PAIR.getPublic();
        RSAKey jwk = new RSAKey.Builder(publicKey).keyID(KEY_ID).build();
        return new JWKSet(jwk).toString();
    }

    public static TokenBuilder token() {
        return new TokenBuilder();
    }

    public static final class TokenBuilder {

        private final JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder();
        private String issuer = "http://issuer.test/realms/test";
        private Instant issuedAt = Instant.now().minusSeconds(30);
        private Instant expiresAt = Instant.now().plusSeconds(300);

        private TokenBuilder() {
        }

        public TokenBuilder issuer(String issuer) {
            this.issuer = issuer;
            return this;
        }

        public TokenBuilder subject(String subject) {
            claims.subject(subject);
            return this;
        }

        public TokenBuilder issuedAt(Instant issuedAt) {
            this.issuedAt = issuedAt;
            return this;
        }

        public TokenBuilder expiresAt(Instant expiresAt) {
            this.expiresAt = expiresAt;
            return this;
        }

        public TokenBuilder audience(String... audience) {
            claims.audience(List.of(audience));
            return this;
        }

        public TokenBuilder azp(String azp) {
            claims.claim("azp", azp);
            return this;
        }

        public TokenBuilder realmRoles(String... roles) {
            claims.claim("realm_access", Map.of("roles", List.of(roles)));
            return this;
        }

        public TokenBuilder resourceRoles(String client, String... roles) {
            Object existing = claims.build().getClaim("resource_access");
            Map<String, Object> resourceAccess = new LinkedHashMap<>();
            if (existing instanceof Map<?, ?> map) {
                map.forEach((key, value) -> resourceAccess.put(String.valueOf(key), value));
            }
            resourceAccess.put(client, Map.of("roles", List.of(roles)));
            claims.claim("resource_access", resourceAccess);
            return this;
        }

        public TokenBuilder claim(String name, Object value) {
            claims.claim(name, value);
            return this;
        }

        public String build() {
            Date now = Date.from(issuedAt);
            JWTClaimsSet claimSet = claims
                    .issuer(issuer)
                    .issueTime(now)
                    .notBeforeTime(now)
                    .expirationTime(Date.from(expiresAt))
                    .build();
            try {
                SignedJWT jwt = new SignedJWT(
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY_ID).build(),
                        claimSet);
                jwt.sign(new RSASSASigner((RSAPrivateKey) KEY_PAIR.getPrivate()));
                return jwt.serialize();
            } catch (JOSEException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
