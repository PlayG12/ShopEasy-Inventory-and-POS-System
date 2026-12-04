package com.shopeasy.module.auth;

import com.shopeasy.common.BizException;
import com.shopeasy.module.auth.dto.AuthMeResponse;
import com.shopeasy.module.auth.dto.ChangePasswordRequest;
import com.shopeasy.module.auth.dto.LoginRequest;
import com.shopeasy.module.auth.dto.LoginResponse;
import com.shopeasy.module.auth.dto.PublicChangePasswordRequest;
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
        if (employee.getStatus() == null || employee.getStatus() == 0) {
            throw new BizException("账号已离职，请联系管理员");
        }

        Role role = roleMapper.selectById(employee.getRoleId());
        if (role == null) {
            throw new BizException("账号角色异常，请联系管理员");
        }

        String token = jwtService.generate(employee, role);
        boolean mustChangePassword = passwordEncoder.matches("123456", employee.getPasswordHash());
        operationLogService.record(
                employee.getId(),
                employee.getStoreId(),
                employee.getName(),
                employee.getUsername(),
                role.getCategory(),
                "登录",
                "登录系统",
                "工号 " + employee.getUsername() + " 登录成功");
        return new LoginResponse(token, UserView.of(employee, role, storeName(employee.getStoreId())),
                mustChangePassword);
    }

    public AuthMeResponse currentUser(LoginUser loginUser) {
        Employee employee = employeeMapper.selectByUsernameForLogin(loginUser.username());
        if (employee == null) {
            throw new BizException("账号不存在");
        }
        boolean mustChangePassword = passwordEncoder.matches("123456", employee.getPasswordHash());
        return new AuthMeResponse(userService.get(loginUser.id()), mustChangePassword);
    }

    /**
     * 登录页自助修改密码：通过工号 + 原密码校验，无需登录。
     */
    public void changePasswordByLogin(PublicChangePasswordRequest request) {
        Employee employee = employeeMapper.selectByUsernameForLogin(request.getUsername().trim());
        if (employee == null) {
            throw new BizException("工号或原密码不正确");
        }
        if (employee.getStatus() == null || employee.getStatus() == 0) {
            throw new BizException("账号已离职，请联系管理员");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), employee.getPasswordHash())) {
            throw new BizException("工号或原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        employee.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        employeeMapper.updateById(employee);

        Role role = roleMapper.selectById(employee.getRoleId());
        operationLogService.record(
                employee.getId(),
                employee.getStoreId(),
                employee.getName(),
                employee.getUsername(),
                role == null ? null : role.getCategory(),
                "账号安全",
                "修改密码",
                "工号 " + employee.getUsername() + " 在登录页修改了登录密码");
    }

    /**
     * 登录后修改密码，修改后不再强制要求更新初始密码。
     */
    public void changePassword(LoginUser loginUser, ChangePasswordRequest request) {
        Employee employee = employeeMapper.selectByUsernameForLogin(loginUser.username());
        if (employee == null) {
            throw new BizException("账号不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), employee.getPasswordHash())) {
            throw new BizException("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        employee.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        employeeMapper.updateById(employee);

        Role role = roleMapper.selectById(employee.getRoleId());
        operationLogService.record(
                employee.getId(),
                employee.getStoreId(),
                employee.getName(),
                employee.getUsername(),
                role == null ? null : role.getCategory(),
                "账号安全",
                "修改密码",
                "工号 " + employee.getUsername() + " 修改了登录密码");
    }

    private String storeName(Long storeId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeMapper.selectById(storeId);
        return store == null ? null : store.getName();
    }
}
