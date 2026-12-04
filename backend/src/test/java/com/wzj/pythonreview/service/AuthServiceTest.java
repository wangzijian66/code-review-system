package com.wzj.pythonreview.service;

import com.wzj.pythonreview.dto.LoginRequest;
import com.wzj.pythonreview.dto.LoginVO;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.SysRole;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.SysRoleMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.security.JwtTokenProvider;
import com.wzj.pythonreview.security.LoginUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private ClazzMapper clazzMapper;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginReturnsTokenAndUserProfile() {
        SysUser user = new SysUser();
        user.setId(3L);
        user.setUsername("student01");
        user.setPasswordHash("hash");
        user.setRealName("王小明");
        user.setStudentNo("23001010201");
        user.setRoleId(2L);
        user.setClazzId(1L);
        user.setStatus("ENABLED");

        SysRole role = new SysRole();
        role.setId(2L);
        role.setCode("STUDENT");
        role.setName("学生");

        Clazz clazz = new Clazz();
        clazz.setId(1L);
        clazz.setName("计算机2301班");

        LoginUser loginUser = new LoginUser(user, "STUDENT");
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(loginUser);
        when(jwtTokenProvider.generateToken(loginUser)).thenReturn("jwt-token");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(7200L);
        when(sysRoleMapper.selectById(2L)).thenReturn(role);
        when(clazzMapper.selectById(1L)).thenReturn(clazz);

        LoginVO result = authService.login(new LoginRequest("student01", "123456"));

        assertThat(result.token()).isEqualTo("jwt-token");
        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.expiresIn()).isEqualTo(7200L);
        assertThat(result.user().id()).isEqualTo(3L);
        assertThat(result.user().roleCode()).isEqualTo("STUDENT");
        assertThat(result.user().roleName()).isEqualTo("学生");
        assertThat(result.user().clazzName()).isEqualTo("计算机2301班");
        verify(authenticationManager).authenticate(argThat(token ->
                token instanceof UsernamePasswordAuthenticationToken
                        && "student01".equals(token.getPrincipal())
                        && "123456".equals(token.getCredentials())));
        verify(jwtTokenProvider).generateToken(loginUser);
    }
}
