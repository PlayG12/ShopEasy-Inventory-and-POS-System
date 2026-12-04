package com.shopeasy.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shopeasy.common.ApiResponse;
import com.shopeasy.module.user.mapper.RoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleMapper roleMapper;

    @GetMapping
    public ApiResponse<List<Role>> list() {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<Role>()
                .orderByAsc(Role::getSort)
                .orderByAsc(Role::getId);
        return ApiResponse.ok(roleMapper.selectList(wrapper));
    }
}
