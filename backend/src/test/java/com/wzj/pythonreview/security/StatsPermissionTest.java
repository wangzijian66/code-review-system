package com.wzj.pythonreview.security;

import com.wzj.pythonreview.config.CorsConfig;
import com.wzj.pythonreview.config.SecurityConfig;
import com.wzj.pythonreview.controller.StatsController;
import com.wzj.pythonreview.dto.StudentStatsVO;
import com.wzj.pythonreview.dto.TeacherStatsVO;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.service.StatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(StatsPermissionTest.TestConfig.class)
@WebAppConfiguration
class StatsPermissionTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private StatsService statsService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        LoginUser teacher = loginUser(1L, "teacher01", "TEACHER");
        LoginUser student = loginUser(3L, "student01", "STUDENT");

        when(jwtTokenProvider.isTokenValid("teacher-token")).thenReturn(true);
        when(jwtTokenProvider.getUsername("teacher-token")).thenReturn("teacher01");
        when(jwtTokenProvider.isTokenValid("student-token")).thenReturn(true);
        when(jwtTokenProvider.getUsername("student-token")).thenReturn("student01");
        when(userDetailsService.loadUserByUsername("teacher01")).thenReturn(teacher);
        when(userDetailsService.loadUserByUsername("student01")).thenReturn(student);

        when(statsService.teacherStats(1L))
                .thenReturn(new TeacherStatsVO(10L, 8L, 6L, new BigDecimal("86.5")));
        when(statsService.studentStats(3L))
                .thenReturn(new StudentStatsVO(4L, 10L, new BigDecimal("88.0")));
    }

    @Test
    void teacherCanReadTeacherStats() throws Exception {
        mockMvc.perform(get("/api/v1/stats/teacher")
                        .header("Authorization", "Bearer teacher-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.courseCount").value(10))
                .andExpect(jsonPath("$.data.activeAssignmentCount").value(8))
                .andExpect(jsonPath("$.data.pendingReviewCount").value(6))
                .andExpect(jsonPath("$.data.averageScore").value(86.5));
    }

    @Test
    void studentCannotReadTeacherStats() throws Exception {
        mockMvc.perform(get("/api/v1/stats/teacher")
                        .header("Authorization", "Bearer student-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void studentCanReadStudentStats() throws Exception {
        mockMvc.perform(get("/api/v1/stats/student")
                        .header("Authorization", "Bearer student-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.pendingAssignmentCount").value(4))
                .andExpect(jsonPath("$.data.submittedCount").value(10))
                .andExpect(jsonPath("$.data.averageScore").value(88.0));
    }

    @Test
    void teacherCannotReadStudentStats() throws Exception {
        mockMvc.perform(get("/api/v1/stats/student")
                        .header("Authorization", "Bearer teacher-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/stats/teacher"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    private LoginUser loginUser(Long id, String username, String roleCode) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setPasswordHash("hash");
        user.setStatus("ENABLED");
        return new LoginUser(user, roleCode);
    }

    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            CorsConfig.class,
            RestAuthenticationEntryPoint.class,
            RestAccessDeniedHandler.class
    })
    static class TestConfig {

        @Bean
        StatsService statsService() {
            return mock(StatsService.class);
        }

        @Bean
        StatsController statsController(StatsService statsService) {
            return new StatsController(statsService);
        }

        @Bean
        JwtTokenProvider jwtTokenProvider() {
            return mock(JwtTokenProvider.class);
        }

        @Bean
        CustomUserDetailsService customUserDetailsService() {
            return mock(CustomUserDetailsService.class);
        }

        @Bean
        JwtAuthenticationFilter jwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                                        CustomUserDetailsService userDetailsService) {
            return new JwtAuthenticationFilter(jwtTokenProvider, userDetailsService);
        }
    }
}
