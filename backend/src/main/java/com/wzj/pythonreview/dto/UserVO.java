package com.wzj.pythonreview.dto;

public record UserVO(
        Long id,
        String username,
        String realName,
        String studentNo,
        String roleCode,
        String roleName,
        Long clazzId,
        String clazzName
) {
}
