
package org.egov.user.security;

import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.common.util.OAuth2Utils;
import org.springframework.security.oauth2.provider.OAuth2Authentication;
import org.springframework.security.oauth2.provider.OAuth2Request;
import org.springframework.security.oauth2.provider.token.AuthenticationKeyGenerator;
import org.springframework.stereotype.Component;

@Component
public class CustomAuthenticationKeyGenerator implements AuthenticationKeyGenerator {

    private static final String CLIENT_ID = "client_id";
    private static final String SCOPE = "scope";
    private static final String USERNAME = "username";

    @Value("${key.generator.hash.algorithm}")
    private String hashAlgorithm;

    @Override
    public String extractKey(OAuth2Authentication authentication) {

        OAuth2Request request = authentication.getOAuth2Request();

        Map<String, String> values = new LinkedHashMap<>();

        values.put(CLIENT_ID, request.getClientId());

        if (authentication.getUserAuthentication() != null
                && authentication.getUserAuthentication().getName() != null) {
            values.put(USERNAME, authentication.getUserAuthentication().getName());
        }

        if (request.getScope() != null && !request.getScope().isEmpty()) {
            values.put(SCOPE, OAuth2Utils.formatParameterList(request.getScope()));
        }

        // Preserve tenantId in the authentication key.
        if (request.getRequestParameters().containsKey("tenantId")) {
            String tenantId = request.getRequestParameters().get("tenantId");
            if (tenantId != null && !tenantId.isEmpty()) {
                values.put("tenantId", tenantId);
            }
        }

        return generateHash(values);
    }

    private String generateHash(Map<String, String> values) {

        MessageDigest digest;

        try {
            digest = MessageDigest.getInstance(hashAlgorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    hashAlgorithm + " algorithm not available.", e);
        }

        try {
            byte[] bytes = digest.digest(values.toString().getBytes("UTF-8"));

            return String.format("%032x", new BigInteger(1, bytes));

        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 encoding not available.", e);
        }
    }
}
