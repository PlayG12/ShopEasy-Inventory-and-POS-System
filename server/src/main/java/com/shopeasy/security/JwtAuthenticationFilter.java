package com.shopeasy.security;

import com.shopeasy.module.user.Employee;
import com.shopeasy.module.user.Role;
import com.shopeasy.module.user.mapper.EmployeeMapper;
import com.shopeasy.module.user.mapper.RoleMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final EmployeeMapper employeeMapper;
    private final RoleMapper roleMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Long employeeId = jwtService.parseEmployeeId(header.substring(7));
                Employee employee = employeeMapper.selectById(employeeId);
                if (employee != null && employee.getStatus() != null && employee.getStatus() == 1) {
                    Role role = roleMapper.selectById(employee.getRoleId());
                    if (role != null) {
                        LoginUser loginUser = new LoginUser(
                                employee.getId(),
                                employee.getName(),
                                employee.getUsername(),
                                role.getCode(),
                                role.getName(),
                                role.getCategory(),
                                employee.getStoreId()
                        );
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        loginUser,
                                        null,
                                        List.of(new SimpleGrantedAuthority("ROLE_" + role.getCode())));
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
