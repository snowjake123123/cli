package com.huake.erp.user.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysSecurityPolicy;
import com.huake.erp.user.service.SysSecurityPolicyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 安全策略(SysSecurityPolicy)表控制层
 *
 * @author kimi
 * @since 2023-11-06
 */
@RestController
@Api(tags = "安全策略管理")
@RequestMapping(ApiUrlConstant.USER + "sysSecurityPolicy")
public class SysSecurityPolicyController {
    /**
     * 服务对象
     */
    @Resource
    private SysSecurityPolicyService sysSecurityPolicyService;

    /**
     * 获取当前组织安全策略
     *
     * @return 当前组织安全策略
     */
    @ApiOperation(value = "获取当前组织安全策略")
    @GetMapping("/detail")
    public BaseResult<SysSecurityPolicy> detail() {
        return BaseResult.ofSuccess(sysSecurityPolicyService.detail(SecurityUtil.getUser()));
    }

    /**
     * 修改当前组织安全策略
     *
     * @param policy 安全策略更新对象
     * @return 是否成功
     */
    @ApiOperation(value = "修改当前组织安全策略")
    @SysLog(value = "修改当前组织安全策略", logType = LogEnumType.UPDATE)
    @PostMapping("/edit")
    public BaseResult<Object> edit(@Validated @RequestBody SysSecurityPolicy policy) {
        return BaseResult.ofSuccess(sysSecurityPolicyService.edit(policy));
    }
}

