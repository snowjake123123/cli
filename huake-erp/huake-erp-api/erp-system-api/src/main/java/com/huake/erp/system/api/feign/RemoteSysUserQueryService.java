package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.WmsUserCandidateDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageReqDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageRespDto;
import com.huake.erp.system.api.dto.WmsUserCandidateResolveReqDto;
import com.huake.erp.user.entity.SysUser;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 用户搜索服务实现类
 *
 * @author 杨海生
 * @since 2025-7-15
 */
@FeignClient(contextId = "remoteSysUserQueryService", value = ServiceNameConstants.SYSTEM_SERVICE, path = ApiUrlConstant.USER + "query")
public interface RemoteSysUserQueryService {

    /**
     * 根据用户id集合批量查询用户信息
     * 定时任务、MQ 消费等无登录上下文场景也会调用，需免鉴权放行
     *
     * @param userIds      用户id集合
     * @param ignoreTenant 是否忽略mybatis-plus自动拼接租户条件
     * @return 用户信息
     */
    @IgnoreAuth
    @PostMapping("getUserByIds")
    BaseResult<List<SysUser>> getUserByIds(@RequestParam("userIds") List<Long> userIds, @RequestParam("ignoreTenant") Boolean ignoreTenant);

    /**
     * 查询当前组织启用用户候选，供 WMS 制单人漏斗分页使用。
     *
     * @param request 候选分页请求
     * @return 轻量用户候选分页
     */
    @PostMapping("wmsCandidatePage")
    BaseResult<WmsUserCandidatePageRespDto> wmsCandidatePage(
            @RequestBody WmsUserCandidatePageReqDto request);

    /**
     * 按用户 ID 和姓名关键字批量解析当前组织用户。
     *
     * @param request 批量解析请求
     * @return 轻量用户候选
     */
    @PostMapping("wmsCandidateResolve")
    BaseResult<List<WmsUserCandidateDto>> wmsCandidateResolve(
            @RequestBody WmsUserCandidateResolveReqDto request);
}
