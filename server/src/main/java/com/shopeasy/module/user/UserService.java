package com.shopeasy.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.module.user.dto.EmployeeCreateRequest;
import com.shopeasy.module.user.dto.EmployeeUpdateRequest;
import com.shopeasy.module.user.dto.UserRequest;
import com.shopeasy.module.user.dto.UserView;
import com.shopeasy.module.user.mapper.EmployeeMapper;
import com.shopeasy.module.user.mapper.RoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";
    private static final int MAX_PAGE_SIZE = 200;

    private final EmployeeMapper employeeMapper;
    private final RoleMapper roleMapper;
    private final StoreMapper storeMapper;
    private final PasswordEncoder passwordEncoder;

    public PageResult<UserView> page(long page, long size, String keyword, Long roleId, Long storeId) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Employee::getName, kw)
                    .or().like(Employee::getUsername, kw)
                    .or().like(Employee::getPhone, kw));
        }
        if (roleId != null) {
            wrapper.eq(Employee::getRoleId, roleId);
        }
        if (storeId != null) {
            wrapper.eq(Employee::getStoreId, storeId);
        }
        wrapper.orderByAsc(Employee::getRoleId).orderByDesc(Employee::getId);

        Page<Employee> result = employeeMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        Map<Long, Role> roles = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(Role::getId, role -> role));
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        var records = result.getRecords().stream()
                .map(employee -> UserView.of(
                        employee,
                        roles.get(employee.getRoleId()),
                        employee.getStoreId() == null ? null : storeNames.get(employee.getStoreId())))
                .toList();
        return new PageResult<>(records, result.getTotal(), safePage, safeSize);
    }

    public UserView get(Long id) {
        Employee employee = requireEmployee(id);
        Role role = roleMapper.selectById(employee.getRoleId());
        return UserView.of(employee, role, storeName(employee.getStoreId()));
    }

    @Transactional
    public Long create(UserRequest request) {
        Role role = requireRole(request.getRoleId());
        ensureUsernameUnique(request.getUsername(), null);

        if (SUPER_ADMIN_CODE.equals(role.getCode()) && countByRole(role.getId()) > 0) {
            throw new BizException("超级管理员只能有一个");
        }

        String password = StringUtils.hasText(request.getPassword())
                ? request.getPassword()
                : "123456";
        validatePassword(password);
        Long storeId = resolveStoreId(role, request.getStoreId());

        Employee employee = new Employee();
        employee.setName(request.getName().trim());
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setJobTitle(trimToNull(request.getJobTitle()));
        employee.setUsername(request.getUsername().trim());
        employee.setPasswordHash(passwordEncoder.encode(password));
        employee.setRoleId(role.getId());
        employee.setStoreId(storeId);
        employee.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        employeeMapper.insert(employee);
        return employee.getId();
    }

    @Transactional
    public void update(Long id, UserRequest request) {
        Employee employee = requireEmployee(id);
        Role currentRole = requireRole(employee.getRoleId());
        Role newRole = requireRole(request.getRoleId());

        if (SUPER_ADMIN_CODE.equals(currentRole.getCode())) {
            if (!newRole.getId().equals(currentRole.getId())) {
                throw new BizException("超级管理员账号不可变更角色");
            }
            if (request.getStatus() != null && request.getStatus() == 0) {
                throw new BizException("超级管理员账号不可停用");
            }
        } else if (SUPER_ADMIN_CODE.equals(newRole.getCode()) && countByRole(newRole.getId()) > 0) {
            throw new BizException("超级管理员只能有一个");
        }

        ensureUsernameUnique(request.getUsername(), id);
        Long storeId = resolveStoreId(newRole, request.getStoreId());

        employee.setName(request.getName().trim());
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setJobTitle(trimToNull(request.getJobTitle()));
        employee.setUsername(request.getUsername().trim());
        employee.setRoleId(newRole.getId());
        employee.setStoreId(storeId);
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getPassword())) {
            validatePassword(request.getPassword());
            employee.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        employeeMapper.updateById(employee);
    }

    /**
     * 员工管理：仅修改基础信息，不涉及角色与密码。
     */
    /**
     * 员工管理新增员工：工号按「入职年月 + 4 位序号」自动生成，初始密码 123456。
     */
    @Transactional
    public UserView createEmployee(EmployeeCreateRequest request) {
        Role role = requireRole(request.getRoleId());
        if (SUPER_ADMIN_CODE.equals(role.getCode())) {
            throw new BizException("超级管理员只能有一个");
        }
        validateStatus(request.getStatus());
        Long storeId = resolveStoreId(role, request.getStoreId());

        Employee employee = new Employee();
        employee.setName(request.getName().trim());
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setJobTitle(trimToNull(request.getJobTitle()));
        employee.setUsername(generateEmployeeNo());
        employee.setPasswordHash(passwordEncoder.encode("123456"));
        employee.setRoleId(role.getId());
        employee.setStoreId(storeId);
        employee.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        employeeMapper.insert(employee);
        return UserView.of(employee, role, storeName(storeId));
    }

    private String generateEmployeeNo() {
        String prefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        Employee latest = employeeMapper.selectOne(new LambdaQueryWrapper<Employee>()
                .likeRight(Employee::getUsername, prefix)
                .orderByDesc(Employee::getUsername)
                .last("limit 1"));
        int sequence = 1;
        if (latest != null) {
            try {
                sequence = Integer.parseInt(latest.getUsername().substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                sequence = 1;
            }
        }
        return prefix + String.format("%04d", sequence);
    }

    private void validateStatus(Integer status) {
        if (status != null && status != 0 && status != 1 && status != 2 && status != 3) {
            throw new BizException("员工状态不正确");
        }
    }

    @Transactional
    public void updateProfile(Long id, EmployeeUpdateRequest request) {
        Employee employee = requireEmployee(id);
        Role role = requireRole(employee.getRoleId());

        validateStatus(request.getStatus());
        if (SUPER_ADMIN_CODE.equals(role.getCode()) && request.getStatus() != null && request.getStatus() == 0) {
            throw new BizException("超级管理员账号不可设为离职");
        }

        employee.setName(request.getName().trim());
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setJobTitle(trimToNull(request.getJobTitle()));
        employee.setStoreId(resolveStoreId(role, request.getStoreId()));
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        employeeMapper.updateById(employee);
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = requireEmployee(id);
        Role role = requireRole(employee.getRoleId());
        if (SUPER_ADMIN_CODE.equals(role.getCode())) {
            throw new BizException("超级管理员账号不可删除");
        }
        employeeMapper.deleteById(id);
    }

    private Employee requireEmployee(Long id) {
        Employee employee = employeeMapper.selectById(id);
        if (employee == null) {
            throw new BizException("用户不存在");
        }
        return employee;
    }

    private Role requireRole(Long roleId) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException("角色不存在");
        }
        return role;
    }

    /**
     * 管理员不属于具体门店；其他角色必须选择门店。
     */
    private Long resolveStoreId(Role role, Long storeId) {
        if (!"USER".equals(role.getCategory())) {
            return null;
        }
        if (storeId == null) {
            throw new BizException("请选择所属门店");
        }
        if (storeMapper.selectById(storeId) == null) {
            throw new BizException("门店不存在");
        }
        return storeId;
    }

    private String storeName(Long storeId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeMapper.selectById(storeId);
        return store == null ? null : store.getName();
    }

    private void ensureUsernameUnique(String username, Long excludeId) {
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<Employee>()
                .eq(Employee::getUsername, username.trim());
        if (excludeId != null) {
            wrapper.ne(Employee::getId, excludeId);
        }
        if (employeeMapper.selectCount(wrapper) > 0) {
            throw new BizException("工号已存在");
        }
    }

    private long countByRole(Long roleId) {
        return employeeMapper.selectCount(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getRoleId, roleId));
    }

    private void validatePassword(String password) {
        if (password.length() < 6 || password.length() > 32) {
            throw new BizException("密码长度需为 6-32 位");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
