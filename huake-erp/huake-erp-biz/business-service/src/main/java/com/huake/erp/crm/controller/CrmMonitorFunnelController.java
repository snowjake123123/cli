package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmMonitorFunnelService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 监管客户漏斗查询
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/base/monitor/funnel")
@Api(tags = "监管客户管理漏斗筛选")
public class CrmMonitorFunnelController {

    @Resource
    private CrmMonitorFunnelService crmMonitorFunnelService;

    @ApiOperation("获取当前列表分管人信息")
    @PostMapping("/charge/user")
    public BaseResult<Page<SysUser>> funnelChargeUser(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelChargeUser(pageSel);
    }

    @ApiOperation("部门信息")
    @PostMapping("/dept")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelDept(pageSel);
    }

    @ApiOperation("客户来源")
    @PostMapping("/source")
    public BaseResult<Page<String>> funnelSource(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelSource(pageSel);
    }

    @ApiOperation("客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> funnelTraceStatus(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelTraceStatus(pageSel);
    }

    @ApiOperation("客户业务类型")
    @PostMapping("/business_type")
    public BaseResult<Page<String>> funnelBusinessType(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelBusinessType(pageSel);
    }

    @ApiOperation("客户标签")
    @PostMapping("/customerTag")
    public BaseResult<Page<String>> funnelCustomerTagName(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorFunnelService.funnelCustomerTagName(pageSel);
    }

}
