package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wzj.pythonreview.dto.LoginRequest;
import com.wzj.pythonreview.dto.LoginVO;
import com.wzj.pythonreview.dto.UserVO;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.SysRole;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.SysRoleMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.security.JwtTokenProvider;
import com.wzj.pythonreview.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;

    private final JwtTokenProvider jwtTokenProvider;

    private final SysUserMapper sysUserMapper;

    private final SysRoleMapper sysRoleMapper;

    private final ClazzMapper clazzMapper;

    public LoginVO login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String token = jwtTokenProvider.generateToken(loginUser);
        return new LoginVO(
                token,
                "Bearer",
                jwtTokenProvider.getExpirationSeconds(),
                buildUserVO(loginUser.getUser(), loginUser.getRoleCode())
        );
    }

    public UserVO getCurrentUser(String username) {
        SysUser user = sysUserMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)
        );
        if (user == null) {
            throw new IllegalStateException("当前登录用户不存在");
        }
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        if (role == null) {
            throw new IllegalStateException("当前登录用户角色不存在");
        }
        return buildUserVO(user, role.getCode());
    }

    private UserVO buildUserVO(SysUser user, String roleCode) {
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        Clazz clazz = user.getClazzId() == null ? null : clazzMapper.selectById(user.getClazzId());
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getStudentNo(),
                roleCode,
                role == null ? null : role.getName(),
                user.getClazzId(),
                clazz == null ? null : clazz.getName()
        );
    }
}
