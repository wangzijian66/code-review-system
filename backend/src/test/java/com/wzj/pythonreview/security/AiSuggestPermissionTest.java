package com.wzj.pythonreview.security;

import com.wzj.pythonreview.config.CorsConfig;
import com.wzj.pythonreview.config.SecurityConfig;
import com.wzj.pythonreview.controller.AssignmentController;
import com.wzj.pythonreview.dto.AiSuggestResponse;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.service.AiAssignmentSuggester;
import com.wzj.pythonreview.service.AssignmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(AiSuggestPermissionTest.TestConfig.class)
@WebAppConfiguration
class AiSuggestPermissionTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AiAssignmentSuggester aiAssignmentSuggester;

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

        when(jwtTokenProvider.isTokenValid("teacher-token")).thenReturn(true);
        when(jwtTokenProvider.getUsername("teacher-token")).thenReturn("teacher01");
        when(jwtTokenProvider.isTokenValid("student-token")).thenReturn(true);
        when(jwtTokenProvider.getUsername("student-token")).thenReturn("student01");
        when(userDetailsService.loadUserByUsername("teacher01"))
                .thenReturn(loginUser(1L, "teacher01", "TEACHER"));
        when(userDetailsService.loadUserByUsername("student01"))
                .thenReturn(loginUser(3L, "student01", "STUDENT"));
    }

    @Test
    void teacherCanCallAiSuggest() throws Exception {
        when(aiAssignmentSuggester.suggest(any()))
                .thenReturn(new AiSuggestResponse(List.of(), List.of(), List.of()));

        mockMvc.perform(post("/api/v1/assignments/ai-suggest")
                        .header("Authorization", "Bearer teacher-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void studentCannotCallAiSuggest() throws Exception {
        mockMvc.perform(post("/api/v1/assignments/ai-suggest")
                        .header("Authorization", "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    private String requestBody() {
        return """
                {"title":"字符串反转","description":"读取一行字符串，输出反转后的结果；空输入返回空字符串。","totalScore":100,"language":"python"}
                """;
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
        AssignmentService assignmentService() {
            return mock(AssignmentService.class);
        }

        @Bean
        AiAssignmentSuggester aiAssignmentSuggester() {
            return mock(AiAssignmentSuggester.class);
        }

        @Bean
        AssignmentController assignmentController(AssignmentService assignmentService,
                                                  AiAssignmentSuggester aiAssignmentSuggester) {
            return new AssignmentController(assignmentService, aiAssignmentSuggester);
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
