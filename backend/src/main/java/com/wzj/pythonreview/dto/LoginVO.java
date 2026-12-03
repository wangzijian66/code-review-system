package com.wzj.pythonreview.dto;

public record LoginVO(
        String token,
        String tokenType,
        long expiresIn,
        UserVO user
) {
}
