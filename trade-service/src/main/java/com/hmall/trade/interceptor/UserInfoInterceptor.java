package com.hmall.trade.interceptor;

import com.hmall.common.utils.UserContext;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class UserInfoInterceptor implements HandlerInterceptor {

    private static final String USER_INFO_HEADER = "user-info";
    private static final Long DEFAULT_USER = 1L;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userInfo = request.getHeader(USER_INFO_HEADER);
        Long userId = DEFAULT_USER;
        if (StringUtils.hasText(userInfo)) {
            try {
                userId = Long.valueOf(userInfo);
            } catch (NumberFormatException ignored) {
                userId = DEFAULT_USER;
            }
        }
        UserContext.setUser(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.removeUser();
    }
}
