package com.shopeasy.module.log;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.log.dto.OperationLogView;
import com.shopeasy.module.log.mapper.OperationLogMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OperationLogService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final int MAX_DETAIL_LENGTH = 500;

    private final OperationLogMapper operationLogMapper;

    /**
     * 记录当前登录员工的操作，日志只追加。
     */
    public void recordCurrent(Long storeId, String module, String action, String detail) {
        LoginUser user = CurrentUser.get();
        record(user.id(),
                storeId == null ? user.storeId() : storeId,
                user.name(),
                user.username(),
                user.roleCategory(),
                module,
                action,
                detail);
    }

    /**
     * 登录等未建立 SecurityContext 的场景使用。
     */
    public void record(Long employeeId, Long storeId, String employeeName, String employeeNo,
                       String operatorType, String module, String action, String detail) {
        OperationLog log = new OperationLog();
        log.setStoreId(storeId);
        log.setEmployeeId(employeeId);
        log.setEmployeeName(employeeName);
        log.setEmployeeNo(employeeNo);
        log.setOperatorType(operatorType);
        log.setModule(module);
        log.setAction(action);
        log.setDetail(truncate(detail));
        operationLogMapper.insert(log);
    }

    /**
     * 所有日志仅老板（超级管理员）可删除。
     */
    public void delete(Long storeId, Long logId) {
        OperationLog log = operationLogMapper.selectById(logId);
        if (log == null || !storeId.equals(log.getStoreId())) {
            throw new BizException("日志不存在");
        }

        LoginUser user = CurrentUser.get();
        if (!"SUPER_ADMIN".equals(user.roleCode())) {
            throw new BizException("只有老板可以删除日志");
        }
        operationLogMapper.deleteById(logId);
    }

    public PageResult<OperationLogView> page(Long storeId, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .eq(OperationLog::getStoreId, storeId)
                .orderByDesc(OperationLog::getCreatedAt)
                .orderByDesc(OperationLog::getId);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        return new PageResult<>(
                result.getRecords().stream().map(OperationLogView::of).toList(),
                result.getTotal(),
                safePage,
                safeSize);
    }

    private String truncate(String detail) {
        if (detail == null || detail.length() <= MAX_DETAIL_LENGTH) {
            return detail;
        }
        return detail.substring(0, MAX_DETAIL_LENGTH);
    }
}
