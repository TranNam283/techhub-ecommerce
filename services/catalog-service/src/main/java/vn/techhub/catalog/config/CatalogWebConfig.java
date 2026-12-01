package vn.techhub.catalog.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Configuration
public class CatalogWebConfig implements WebMvcConfigurer {
    private final byte[] adminToken;
    private final String storefrontOrigin;

    public CatalogWebConfig(@Value("${catalog.admin-token}") String adminToken,
                            @Value("${catalog.storefront-origin}") String storefrontOrigin) {
        this.adminToken = adminToken.getBytes(StandardCharsets.UTF_8);
        this.storefrontOrigin = storefrontOrigin;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (adminToken.length == 0) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình token quản trị.");
                }
                String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                        || !MessageDigest.isEqual(adminToken, authorization.substring(7).getBytes(StandardCharsets.UTF_8))) {
                    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cần Bearer token hợp lệ.");
                }
                return true;
            }
        }).addPathPatterns("/api/v1/admin/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        for (String path : List.of("/api/v1/categories", "/api/v1/brands", "/api/v1/products/**")) {
            registry.addMapping(path).allowedOrigins(storefrontOrigin).allowedMethods("GET");
        }
    }
}
