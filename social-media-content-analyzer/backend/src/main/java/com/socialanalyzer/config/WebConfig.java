package com.socialanalyzer.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/*
 * The frontend is served by the same Spring Boot application, so no
 * cross-origin configuration is required for the normal localhost flow.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
