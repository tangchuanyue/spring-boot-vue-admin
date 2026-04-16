package com.zoctan.api.filter;

import com.zoctan.api.core.jwt.JwtUtil;
import com.zoctan.api.util.IpUtils;
import com.zoctan.api.util.UrlUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 身份认证过滤器
 *
 * @author Zoctan
 * @date 2018/05/27
 */
@Slf4j
@Component
public class AuthenticationFilter implements Filter {
  @Resource private JwtUtil jwtUtil;

  @Override
  public void init(final FilterConfig filterConfig) {
    AuthenticationFilter.log.debug("==> AuthenticationFilter init");
  }

  @Override
  public void doFilter(
      final ServletRequest servletRequest,
      final ServletResponse servletResponse,
      final FilterChain filterChain)
      throws IOException, ServletException {
    final HttpServletRequest request = (HttpServletRequest) servletRequest;
    final HttpServletResponse response = (HttpServletResponse) servletResponse;

    AuthenticationFilter.log.debug(
        "==> IP<{}> Request: [{}] {}",
        IpUtils.getIpAddress(),
        request.getMethod(),
        UrlUtils.getMappingUrl(request));

    final String token = this.jwtUtil.getTokenFromRequest(request);
    if (!StringUtils.isEmpty(token)) {
      final String name = this.jwtUtil.getName(token);
      AuthenticationFilter.log.debug("==> Account<{}> token: {}", name, token);

      if (name != null && SecurityContextHolder.getContext().getAuthentication() == null) {
        if (this.jwtUtil.validateToken(token)) {
          final UsernamePasswordAuthenticationToken authentication =
              this.jwtUtil.getAuthentication(name, token);

          authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

          // 向 security 上下文中注入已认证的账户
          // 之后可以直接在控制器 controller 的入参获得 Principal 或 Authentication
          SecurityContextHolder.getContext().setAuthentication(authentication);
          AuthenticationFilter.log.debug(
              "==> Account<{}> is authorized, set security context", name);
        }
      }
    } else {
      AuthenticationFilter.log.debug(
          "==> IP<{}> Without token, Request: [{}] {}",
          IpUtils.getIpAddress(),
          request.getMethod(),
          UrlUtils.getMappingUrl(request));
    }
    filterChain.doFilter(request, response);
  }

  @Override
  public void destroy() {
    AuthenticationFilter.log.debug("==> AuthenticationFilter destroy");
  }
}
