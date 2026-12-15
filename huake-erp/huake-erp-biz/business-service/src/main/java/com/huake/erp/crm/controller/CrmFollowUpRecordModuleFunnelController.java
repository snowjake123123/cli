package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmFollowUpRecordModuleFunnelService;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户跟进记录
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@RestController
@Api(tags = "客户跟进记录模块漏斗筛选")
@RequestMapping(ApiUrlConstant.CRM + "follow_up/record/module/funnel")
public class CrmFollowUpRecordModuleFunnelController {

    @Resource
    private CrmFollowUpRecordModuleFunnelService crmFollowUpRecordModuleFunnelService;

    /**
     * 漏斗跟进来源
     */
    @PostMapping("/mode_name")
    @ApiOperation("漏斗跟进来源")
    public BaseResult<Page<String>> funnelFollowUpModeName(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelFollowUpModeName(pageSelVo);
    }

    /**
     * 漏斗记录人
     */
    @PostMapping("/recorder")
    @ApiOperation("漏斗记录人")
    public BaseResult<Page<SysUser>> funnelFollowUpName(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelFollowUpName(pageSelVo);
    }

    /**
     * 漏斗部门
     */
    @PostMapping("/dept")
    @ApiOperation("漏斗部门")
    public BaseResult<Page<SysDept>> funnelDeptName(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelDeptName(pageSelVo);
    }

    /**
     * 漏斗分管人
     */
    @PostMapping("/charge/user")
    @ApiOperation("漏斗分管人")
    public BaseResult<Page<SysUser>> funnelChargeUser(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelChargeUser(pageSelVo);
    }

    /**
     * 漏斗客户来源
     */
    @PostMapping("/source")
    @ApiOperation("漏斗客户来源")
    public BaseResult<Page<String>> funnelSource(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelSource(pageSelVo);
    }

    /**
     * 漏斗跟进状态
     */
    @PostMapping("/trace_status")
    @ApiOperation("漏斗跟进状态")
    public BaseResult<Page<String>> funnelTraceStatus(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelTraceStatus(pageSelVo);
    }

    /**
     * 漏斗业务类型
     */
    @PostMapping("/business_type")
    @ApiOperation("漏斗业务类型")
    public BaseResult<Page<String>> funnelBusinessType(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleFunnelService.funnelBusinessType(pageSelVo);
    }

}
