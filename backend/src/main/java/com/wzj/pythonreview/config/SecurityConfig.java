package com.wzj.pythonreview.config;

import com.wzj.pythonreview.security.CustomUserDetailsService;
import com.wzj.pythonreview.security.JwtAuthenticationFilter;
import com.wzj.pythonreview.security.RestAccessDeniedHandler;
import com.wzj.pythonreview.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    private final RestAuthenticationEntryPoint authenticationEntryPoint;

    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/login", "/api/v1/health").permitAll()
                        .requestMatchers("/api/v1/demo/**").hasRole("TEACHER")
                        .requestMatchers("/api/v1/courses", "/api/v1/courses/**",
                                        "/api/v1/classes", "/api/v1/classes/**",
                                        "/api/v1/students", "/api/v1/students/**",
                                        "/api/v1/assignments", "/api/v1/assignments/**")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/student/assignments", "/api/v1/student/assignments/**")
                        .hasRole("STUDENT")
                        .requestMatchers("/api/v1/student/submissions", "/api/v1/student/submissions/**")
                        .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/submissions", "/api/v1/submissions/")
                        .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/submissions/*/ai-review")
                        .hasRole("TEACHER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/submissions/*/rejudge")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/ai-reviews", "/api/v1/ai-reviews/**")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/reviews", "/api/v1/reviews/**")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/grades/my")
                        .hasRole("STUDENT")
                        .requestMatchers("/api/v1/grades", "/api/v1/grades/**")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/stats/teacher")
                        .hasRole("TEACHER")
                        .requestMatchers("/api/v1/stats/student")
                        .hasRole("STUDENT")
                        .requestMatchers("/api/v1/submissions", "/api/v1/submissions/**")
                        .hasAnyRole("TEACHER", "STUDENT")
                        .anyRequest().authenticated())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(CustomUserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}

