package com.shopeasy.module.auth;

import com.shopeasy.common.BizException;
import com.shopeasy.module.auth.dto.LoginRequest;
import com.shopeasy.module.auth.dto.LoginResponse;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.module.user.Employee;
import com.shopeasy.module.user.Role;
import com.shopeasy.module.user.UserService;
import com.shopeasy.module.user.dto.UserView;
import com.shopeasy.module.user.mapper.EmployeeMapper;
import com.shopeasy.module.user.mapper.RoleMapper;
import com.shopeasy.security.JwtService;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final EmployeeMapper employeeMapper;
    private final RoleMapper roleMapper;
    private final StoreMapper storeMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;
    private final OperationLogService operationLogService;

    public LoginResponse login(LoginRequest request) {
        Employee employee = employeeMapper.selectByUsernameForLogin(request.getUsername().trim());
        if (employee == null || !passwordEncoder.matches(request.getPassword(), employee.getPasswordHash())) {
            throw new BizException("工号或密码错误");
        }
        if (employee.getStatus() == null || employee.getStatus() != 1) {
            throw new BizException("账号已被停用，请联系管理员");
        }

        Role role = roleMapper.selectById(employee.getRoleId());
        if (role == null) {
            throw new BizException("账号角色异常，请联系管理员");
        }

        String token = jwtService.generate(employee, role);
        operationLogService.record(
                employee.getId(),
                employee.getStoreId(),
                employee.getName(),
                employee.getUsername(),
                role.getCategory(),
                "登录",
                "登录系统",
                "工号 " + employee.getUsername() + " 登录成功");
        return new LoginResponse(token, UserView.of(employee, role, storeName(employee.getStoreId())));
    }

    public UserView currentUser(LoginUser loginUser) {
        return userService.get(loginUser.id());
    }

    private String storeName(Long storeId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeMapper.selectById(storeId);
        return store == null ? null : store.getName();
    }
}
