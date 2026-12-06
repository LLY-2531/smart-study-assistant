package com.smartedcation.study.common;

import com.smartedcation.study.exception.ApiException;
import com.smartedcation.utils.CurrentHolder;

/**
 * 当前登录用户上下文（由 TokenFilter 写入 ThreadLocal）
 */
public final class UserContext {

    private UserContext() {
    }

    public static Long currentUserId() {
        Integer id = CurrentHolder.getCurrentId();
        if (id == null) {
            throw new ApiException(401, "未登录或登录已过期");
        }
        return id.longValue();
    }
}
