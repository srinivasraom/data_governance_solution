package com.hospital.registration.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class OpaConfig {

    @Value("${opa.url}")
    private String opaUrl;

    @Value("${opa.policy-path}")
    private String policyPath;

    @Value("${opa.timeout}")
    private int timeout;

    @Bean
    public RestTemplate opaRestTemplate() {
        return new RestTemplate();
    }

    public String getOpaUrl() {
        return opaUrl;
    }

    public String getPolicyPath() {
        return policyPath;
    }

    public int getTimeout() {
        return timeout;
    }

    public String buildPolicyUrl(String policyPackage) {
        return opaUrl + policyPath + "/" + policyPackage;
    }
}
