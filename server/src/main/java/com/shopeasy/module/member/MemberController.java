package com.shopeasy.module.member;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.member.dto.MemberRequest;
import com.shopeasy.module.member.dto.MemberUpdateRequest;
import com.shopeasy.module.member.dto.MemberView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    public ApiResponse<PageResult<MemberView>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long storeId) {
        return ApiResponse.ok(memberService.page(page, size, keyword, storeId));
    }

    @PostMapping
    public ApiResponse<Long> create(@Valid @RequestBody MemberRequest request) {
        return ApiResponse.ok(memberService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody MemberUpdateRequest request) {
        memberService.update(id, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        memberService.delete(id);
        return ApiResponse.ok(null);
    }
}
