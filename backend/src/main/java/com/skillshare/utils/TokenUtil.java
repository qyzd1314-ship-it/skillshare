package com.skillshare.utils;

import cn.hutool.core.util.StrUtil;

public class TokenUtil {

    private static final String BEARER_PREFIX = "Bearer ";

    private TokenUtil() {
    }

    public static String resolveToken(String authorizationHeader) {
        if (StrUtil.isBlank(authorizationHeader)) {
            return null;
        }
        String value = authorizationHeader.trim();
        if (value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            value = value.substring(BEARER_PREFIX.length()).trim();
        }
        return StrUtil.isBlank(value) ? null : value;
    }
}

