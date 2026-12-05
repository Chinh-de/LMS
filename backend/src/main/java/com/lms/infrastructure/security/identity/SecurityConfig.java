package com.lms.infrastructure.security.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;

/** Lớp phân quyền thứ nhất (vai trò hệ thống). Quyền theo khóa học kiểm tra trong use case. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, ActiveUserAuthenticationConverter converter)
            throws Exception {
        return http
                // API không dùng cookie phiên nên không có bề mặt CSRF
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/register", "/actuator/health", "/error")
                        .permitAll()
                        // Khách xem danh mục và trang giới thiệu khóa đã xuất bản
                        .requestMatchers(HttpMethod.GET, "/api/v1/courses", "/api/v1/categories",
                                "/api/v1/courses/*/preview", "/api/v1/courses/subjects").permitAll()
                        // Token đã ký trong đường dẫn thay cho header đăng nhập
                        .requestMatchers(HttpMethod.GET, "/api/v1/playback/*/*.m3u8").permitAll()
                        // Kiểm tra mã chứng chỉ: người ngoài như nhà tuyển dụng cũng dùng được
                        .requestMatchers(HttpMethod.GET, "/api/v1/certificates/*").permitAll()
                        // Cổng thanh toán gọi vào không có token; payment kiểm chữ ký trong nội dung gọi
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/webhooks/*").permitAll()
                        // Khách xem giá và đánh giá ở trang giới thiệu khóa
                        .requestMatchers(HttpMethod.GET, "/api/v1/courses/*/price", "/api/v1/courses/*/reviews")
                        .permitAll()
                        // Danh mục theo quyền cấp được cho vai trò khác; use case kiểm tra quyền
                        .requestMatchers("/api/v1/admin/categories", "/api/v1/admin/categories/*").authenticated()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(JwtKey key) {
        return NimbusJwtDecoder.withSecretKey(key.value()).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
