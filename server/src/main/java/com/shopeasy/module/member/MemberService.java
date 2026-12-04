package com.shopeasy.module.member;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.member.dto.MemberRequest;
import com.shopeasy.module.member.dto.MemberUpdateRequest;
import com.shopeasy.module.member.dto.MemberView;
import com.shopeasy.module.member.mapper.MemberMapper;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final String TYPE_STORE = "STORE";
    private static final String TYPE_PREMIUM = "PREMIUM";

    private final MemberMapper memberMapper;
    private final StoreMapper storeMapper;
    private final OperationLogService operationLogService;

    public PageResult<MemberView> page(long page, long size, String keyword, Long storeId) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Long effectiveStoreId = resolveQueryStoreId(storeId);

        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<>();
        if (effectiveStoreId != null) {
            if (CurrentUser.get().isAdmin()) {
                wrapper.eq(Member::getStoreId, effectiveStoreId);
            } else {
                // 门店员工同时可以看到本店会员与全公司通用的高级会员
                wrapper.and(w -> w.eq(Member::getStoreId, effectiveStoreId)
                        .or().eq(Member::getMemberType, TYPE_PREMIUM));
            }
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Member::getName, kw)
                    .or().like(Member::getPhone, kw));
        }
        wrapper.orderByDesc(Member::getId);

        Page<Member> result = memberMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        var records = result.getRecords().stream()
                .map(member -> MemberView.of(member, storeNames.get(member.getStoreId())))
                .toList();
        return new PageResult<>(records, result.getTotal(), safePage, safeSize);
    }

    @Transactional
    public Long create(MemberRequest request) {
        Long storeId = resolveCreateStoreId(request.getStoreId());
        String phone = request.getPhone().trim();
        String memberType = normalizeMemberType(request.getMemberType());
        ensurePhoneAvailable(phone, storeId, memberType, null);

        LoginUser user = CurrentUser.get();
        Member member = new Member();
        member.setStoreId(storeId);
        member.setMemberType(memberType);
        member.setName(request.getName().trim());
        member.setPhone(phone);
        member.setBalance(request.getBalance() == null ? BigDecimal.ZERO : request.getBalance());
        member.setDiscount(request.getDiscount());
        member.setRegisteredById(user.id());
        member.setRegisteredByName(user.name());
        member.setRegisteredByNo(user.username());
        memberMapper.insert(member);

        operationLogService.recordCurrent(
                storeId,
                "会员登记",
                "新增会员",
                "会员「" + member.getName() + "」，手机号 " + phone
                        + "，类型 " + typeText(memberType));
        return member.getId();
    }

    @Transactional
    public void update(Long id, MemberUpdateRequest request) {
        Member member = requireMember(id);
        ensureStoreAccess(member.getStoreId());

        String phone = request.getPhone().trim();
        String memberType = normalizeMemberType(member.getMemberType());
        ensurePhoneAvailable(phone, member.getStoreId(), memberType, id);

        String oldPhone = member.getPhone();
        member.setPhone(phone);
        member.setBalance(request.getBalance() == null ? BigDecimal.ZERO : request.getBalance());
        member.setDiscount(request.getDiscount());
        memberMapper.updateById(member);

        String discountText = member.getDiscount() == null ? "无" : member.getDiscount().toPlainString();
        operationLogService.recordCurrent(
                member.getStoreId(),
                "会员登记",
                "修改会员",
                "会员「" + member.getName() + "」，手机号 " + oldPhone + " → " + phone
                        + "，余额 ¥" + member.getBalance().toPlainString() + "，优惠 " + discountText);
    }

    @Transactional
    public void delete(Long id) {
        Member member = requireMember(id);
        ensureStoreAccess(member.getStoreId());

        operationLogService.recordCurrent(
                member.getStoreId(),
                "会员登记",
                "删除会员",
                "会员「" + member.getName() + "」，手机号 " + member.getPhone());
        memberMapper.deleteById(id);
    }

    private String normalizeMemberType(String memberType) {
        return TYPE_PREMIUM.equals(memberType) ? TYPE_PREMIUM : TYPE_STORE;
    }

    private String typeText(String memberType) {
        return TYPE_PREMIUM.equals(memberType) ? "高级会员" : "门店会员";
    }

    /**
     * 高级会员手机号全公司唯一；门店会员手机号本店唯一，且不能与高级会员重复。
     */
    private void ensurePhoneAvailable(String phone, Long storeId, String memberType, Long excludeId) {
        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<Member>()
                .eq(Member::getPhone, phone);
        if (excludeId != null) {
            wrapper.ne(Member::getId, excludeId);
        }
        if (TYPE_PREMIUM.equals(memberType)) {
            if (memberMapper.selectCount(wrapper) > 0) {
                throw new BizException("该手机号已被会员使用");
            }
            return;
        }
        wrapper.and(w -> w.eq(Member::getStoreId, storeId)
                .or().eq(Member::getMemberType, TYPE_PREMIUM));
        if (memberMapper.selectCount(wrapper) > 0) {
            throw new BizException("该门店已存在该手机号会员");
        }
    }

    private Long resolveQueryStoreId(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (user.isAdmin()) {
            return storeId;
        }
        if (user.storeId() == null) {
            throw new BizException("当前账号未绑定门店");
        }
        return user.storeId();
    }

    private Long resolveCreateStoreId(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin()) {
            if (user.storeId() == null) {
                throw new BizException("当前账号未绑定门店");
            }
            return user.storeId();
        }
        if (storeId == null) {
            throw new BizException("请选择所属门店");
        }
        requireStore(storeId);
        return storeId;
    }

    private void ensureStoreAccess(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin() && (user.storeId() == null || !user.storeId().equals(storeId))) {
            throw new BizException("无权操作该门店会员");
        }
    }

    private Member requireMember(Long id) {
        Member member = memberMapper.selectById(id);
        if (member == null) {
            throw new BizException("会员不存在");
        }
        return member;
    }

    private Store requireStore(Long storeId) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("门店不存在");
        }
        return store;
    }
}
