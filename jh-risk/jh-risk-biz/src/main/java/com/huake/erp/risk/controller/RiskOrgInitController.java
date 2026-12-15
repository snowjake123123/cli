package com.huake.erp.risk.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.service.RiskOrgInitService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.constraints.NotNull;

/**
 * 风控-新增租户/组织初始化控制层
 * <p>主服务创建组织（新增租户流程）后通过网关HTTP调用本接口，预置风控基础配置：
 * 受控模块种子、滑块验证规则、全局梯次配置、总经理角色白名单。幂等执行。</p>
 *
 * @author workbuddy
 * @since 2026-09-15
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/org")
@Api(tags = "数据泄露风控-组织初始化(内部调用)")
public class RiskOrgInitController {

    @Resource
    private RiskOrgInitService riskOrgInitService;

    /**
     * 组织风控初始化
     *
     * @param req 初始化请求：orgId 组织ID、tenantId 租户ID、gmRoleId 总经理角色ID（可选，缺省兜底查询）
     * @return 本次新增条数
     */
    @PostMapping("init")
    @ApiOperation(value = "组织风控初始化", notes = "幂等：已存在则跳过，返回本次新增条数")
    public BaseResult<Integer> initOrg(@RequestBody @NotNull InitReq req) {
        if (req.getOrgId() == null || req.getTenantId() == null) {
            return BaseResult.ofFail("组织ID与租户ID不能为空");
        }
        int count = riskOrgInitService.initOrg(req.getOrgId(), req.getTenantId(), req.getGmRoleId());
        return BaseResult.ofSuccess(count);
    }

    @Data
    public static class InitReq {
        @NotNull(message = "组织ID不能为空")
        private Long orgId;
        @NotNull(message = "租户ID不能为空")
        private Long tenantId;
        /**
         * 总经理角色ID，为空时则兜底按 role_name='总经理' 精确匹配查询
         */
        private Long gmRoleId;
    }

}
