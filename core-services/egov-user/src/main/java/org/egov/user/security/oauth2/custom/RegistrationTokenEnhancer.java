package org.egov.user.security.oauth2.custom;

import java.util.LinkedHashMap;
import java.util.Map;

import org.egov.user.domain.model.SecureUser;
import org.springframework.security.oauth2.common.DefaultOAuth2AccessToken;
import org.springframework.security.oauth2.common.OAuth2AccessToken;
import org.springframework.security.oauth2.provider.OAuth2Authentication;
import org.springframework.security.oauth2.provider.token.TokenEnhancer;

public class RegistrationTokenEnhancer implements TokenEnhancer {

    @Override
    public OAuth2AccessToken enhance(
            OAuth2AccessToken accessToken,
            OAuth2Authentication authentication) {

        Map<String, Object> additionalInfo = new LinkedHashMap<>();

        Map<String, Object> responseInfo = new LinkedHashMap<>();
        responseInfo.put("api_id", "");
        responseInfo.put("ver", "1.0");
        responseInfo.put("ts", System.currentTimeMillis());
        responseInfo.put("res_msg_id", "");
        responseInfo.put("msg_id", "");
        responseInfo.put("status", "Access Token generated successfully");

        additionalInfo.put("ResponseInfo", responseInfo);

        Object principal = authentication.getPrincipal();

        if (principal instanceof SecureUser) {
            SecureUser secureUser = (SecureUser) principal;

            // Use the same UserRequest mapping as your former
            // legacy CustomTokenEnhancer implementation.
            additionalInfo.put("UserRequest", secureUser.getUser());
        }

        additionalInfo.put("ResponseInfo", responseInfo);

     // Add UserRequest as required by your existing implementation

     DefaultOAuth2AccessToken enhancedToken =
             new DefaultOAuth2AccessToken(accessToken);

     enhancedToken.setAdditionalInformation(additionalInfo);

     return enhancedToken;
    }
}