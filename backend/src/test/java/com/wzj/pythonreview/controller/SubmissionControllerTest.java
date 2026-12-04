package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.dto.SubmissionCreateResult;
import com.wzj.pythonreview.dto.SubmissionStatusVO;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.SubmissionJudgeService;
import com.wzj.pythonreview.service.SubmissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SubmissionControllerTest {

    @Mock
    private SubmissionService submissionService;

    @Mock
    private SubmissionJudgeService submissionJudgeService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SubmissionController(submissionService, submissionJudgeService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        SysUser student = new SysUser();
        student.setId(3L);
        student.setUsername("student01");
        student.setPasswordHash("hash");
        student.setStatus("ENABLED");
        LoginUser loginUser = new LoginUser(student, "STUDENT");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        loginUser, null, loginUser.getAuthorities()
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void submitJsonCreatesSubmissionAndTriggersJudge() throws Exception {
        when(submissionService.createFromJson(eq(3L), any()))
                .thenReturn(new SubmissionCreateResult(99L, "PENDING"));

        mockMvc.perform(post("/api/v1/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignmentId\":1,\"fileName\":\"main.py\",\"sourceCode\":\"print(1)\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.submissionId").value(99))
                .andExpect(jsonPath("$.data.status").value("PENDING"));

        verify(submissionJudgeService).judgeAsync(99L);
    }

    @Test
    void statusEndpointReturnsProgress() throws Exception {
        when(submissionService.getStatus(anyLong(), eq("STUDENT"), eq(99L)))
                .thenReturn(new SubmissionStatusVO(99L, "RUNNING", "正在执行第 2/4 个测试用例",
                        new BigDecimal("0.00"), "2026-12-04 10:00:00"));

        mockMvc.perform(get("/api/v1/submissions/99/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RUNNING"))
                .andExpect(jsonPath("$.data.progressMessage").value("正在执行第 2/4 个测试用例"));
    }
}
