package com.wzj.pythonreview.service;

import com.wzj.pythonreview.dto.SubmissionCreateResult;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import com.wzj.pythonreview.support.MybatisTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        MybatisTestSupport.initEntityMetadata();
    }

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private AssignmentMapper assignmentMapper;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private TestCaseMapper testCaseMapper;

    @Mock
    private RunResultMapper runResultMapper;

    @InjectMocks
    private SubmissionService submissionService;

    @Test
    void createsPendingSubmissionWithNextAttemptNumber() {
        SysUser student = new SysUser();
        student.setId(3L);
        student.setClazzId(1L);

        Assignment assignment = new Assignment();
        assignment.setId(1L);
        assignment.setClazzId(1L);
        assignment.setStatus("PUBLISHED");
        assignment.setDeadline(LocalDateTime.now().plusDays(1));

        Submission latest = new Submission();
        latest.setId(50L);
        latest.setAttemptNo(2);

        when(sysUserMapper.selectById(3L)).thenReturn(student);
        when(assignmentMapper.selectById(1L)).thenReturn(assignment);
        when(submissionMapper.selectOne(any())).thenReturn(latest);
        doAnswer(invocation -> {
            Submission inserted = invocation.getArgument(0);
            inserted.setId(88L);
            return 1;
        }).when(submissionMapper).insert(any(Submission.class));

        SubmissionCreateResult result = submissionService.createSubmission(
                3L, 1L, "main.py", "print('hello')"
        );

        assertThat(result.submissionId()).isEqualTo(88L);
        assertThat(result.status()).isEqualTo("PENDING");

        ArgumentCaptor<Submission> captor = ArgumentCaptor.forClass(Submission.class);
        verify(submissionMapper).insert(captor.capture());
        Submission inserted = captor.getValue();
        assertThat(inserted.getStudentId()).isEqualTo(3L);
        assertThat(inserted.getAssignmentId()).isEqualTo(1L);
        assertThat(inserted.getAttemptNo()).isEqualTo(3);
        assertThat(inserted.getStatus()).isEqualTo("PENDING");
        assertThat(inserted.getFileName()).isEqualTo("main.py");
        assertThat(inserted.getSourceCode()).isEqualTo("print('hello')");
        assertThat(inserted.getSubmittedAt()).isNotNull();
    }
}
