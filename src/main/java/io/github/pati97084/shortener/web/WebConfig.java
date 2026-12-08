package io.github.pati97084.shortener.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ApiKeyInterceptor apiKeyInterceptor;
    private final AdminTokenInterceptor adminTokenInterceptor;

    public WebConfig(ApiKeyInterceptor apiKeyInterceptor, AdminTokenInterceptor adminTokenInterceptor) {
        this.apiKeyInterceptor = apiKeyInterceptor;
        this.adminTokenInterceptor = adminTokenInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminTokenInterceptor).addPathPatterns("/admin/**");
        registry.addInterceptor(apiKeyInterceptor).addPathPatterns("/api/**");
    }
}
