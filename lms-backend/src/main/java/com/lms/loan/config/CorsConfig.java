    package com.lms.loan.config;


    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;
    import org.springframework.web.cors.CorsConfiguration;
    import org.springframework.web.cors.CorsConfigurationSource;
    import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
    import org.springframework.web.filter.CorsFilter;

    import java.util.Arrays;

    @Configuration
    public class CorsConfig {

        @Bean
        public CorsFilter corsFilter() {
            CorsConfiguration config = new CorsConfiguration();

            // Allow your React app
            config.setAllowedOrigins(Arrays.asList(
                    "http://localhost:3000"
            ));

            // Allow all HTTP methods
            config.setAllowedMethods(Arrays.asList(
                    "GET", "POST", "PUT", "DELETE", "OPTIONS","PATCH"
            ));

            // Allow all headers
            config.setAllowedHeaders(Arrays.asList("*"));

            // Allow credentials (cookies, auth headers)
            config.setAllowCredentials(true);

            // Cache preflight for 1 hour
            config.setMaxAge(3600L);

            // Apply to all endpoints
            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration("/**", config);

            return new CorsFilter(source);
        }
    }