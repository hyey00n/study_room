package com.syntaxerror.api.admin;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(AdminProperties.class)
public class AdminWebConfig {

    @Bean
    WebMvcConfigurer adminAuthConfigurer(JwtService jwtService) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new AdminAuthInterceptor(jwtService))
                        .addPathPatterns("/api/admin/**")
                        .excludePathPatterns("/api/admin/login");
            }
        };
    }
}
