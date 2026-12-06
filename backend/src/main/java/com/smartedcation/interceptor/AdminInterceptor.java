package com.smartedcation.interceptor;

import com.smartedcation.utils.CurrentHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 管理员权限拦截器：
 * 班级学员管理、系统信息管理、数据统计管理相关接口只允许 role=ADMIN 访问。
 * 角色来自 JWT，TokenFilter 已解析并放入 ThreadLocal，这里不再查库。
 */
@Slf4j
@Component
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (CurrentHolder.isAdmin()) {
            return true;
        }
        log.warn("非管理员访问受限接口: uri={}, method={}, role={}",
                request.getRequestURI(), request.getMethod(), CurrentHolder.getCurrentRole());

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":0,\"msg\":\"该功能仅管理员可访问\",\"data\":null}");
        return false;
    }
}
