package com.huake.erp.user.controller;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.WmsUserCandidateDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageReqDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageRespDto;
import com.huake.erp.system.api.dto.WmsUserCandidateResolveReqDto;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 用户搜索服务实现类
 *
 * @author 杨海生
 * @since 2025-7-15
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.USER + "query")
@Api(tags = "用户管理")
public class SysUserQueryController {

    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 根据用户id集合批量查询用户信息
     * 定时任务、MQ 消费等无登录上下文场景通过 Feign 免鉴权调用，实现须避免依赖当前登录用户
     *
     * @param userIds      用户id集合
     * @param ignoreTenant 是否忽略mybatis-plus自动拼接租户条件
     * @return 用户信息
     */
    @IgnoreAuth
    @PostMapping("getUserByIds")
    public BaseResult<List<SysUser>> getUserByIds(@RequestParam("userIds") List<Long> userIds, @RequestParam("ignoreTenant") Boolean ignoreTenant) {
        return BaseResult.ofSuccess(sysUserQueryService.getUserByIds(userIds, ignoreTenant));
    }

    /**
     * WMS 制单人候选分页查询。
     *
     * @param request 候选分页条件
     * @return 轻量用户候选分页
     */
    @PostMapping("wmsCandidatePage")
    public BaseResult<WmsUserCandidatePageRespDto> wmsCandidatePage(
            @RequestBody WmsUserCandidatePageReqDto request) {
        return BaseResult.ofSuccess(sysUserQueryService.pageWmsUserCandidates(request));
    }

    /**
     * WMS 制单人候选批量解析。
     *
     * @param request 批量解析条件
     * @return 轻量用户候选
     */
    @PostMapping("wmsCandidateResolve")
    public BaseResult<List<WmsUserCandidateDto>> wmsCandidateResolve(
            @RequestBody WmsUserCandidateResolveReqDto request) {
        return BaseResult.ofSuccess(sysUserQueryService.resolveWmsUserCandidates(request));
    }
}
