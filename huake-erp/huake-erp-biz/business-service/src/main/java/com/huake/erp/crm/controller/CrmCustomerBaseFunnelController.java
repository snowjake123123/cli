package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmCustomerBaseFunnelService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseFunnelVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 动态数据权限 漏斗数据筛选
 *
 * @author heyangyang
 * @since 2023-12-21
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/base")
@Api(tags = "动态数据权限漏斗数据筛选")
public class CrmCustomerBaseFunnelController {

    @Resource
    private CrmCustomerBaseFunnelService crmCustomerBaseFunnelService;

    /**
     * 获取我的客户
     *
     * @param paramVo 请求参数
     * @return 我的客户
     */
    @ApiOperation("我的客户")
    @GetMapping("/my/customer")
    public BaseResult<Integer> myCustomer(CrmCustomerBaseFunnelVo paramVo) {
        return crmCustomerBaseFunnelService.myCustomer(paramVo);
    }

    @ApiOperation("客户来源")
    @PostMapping("/funnel/source")
    public BaseResult<Page<String>> funnelSource(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelSource(crmCustomerBasePageSelVo);
    }

    @ApiOperation("客户跟进状态")
    @PostMapping("/funnel/trace_status")
    public BaseResult<Page<String>> funnelTraceStatus(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelTraceStatus(crmCustomerBasePageSelVo);
    }

    @ApiOperation("客户业务类型")
    @PostMapping("/funnel/business_type")
    public BaseResult<Page<String>> funnelBusinessType(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelBusinessType(crmCustomerBasePageSelVo);
    }

    @ApiOperation("客户标签")
    @PostMapping("/funnel/customerTag")
    public BaseResult<Page<String>> funnelCustomerTagName(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelCustomerTagName(crmCustomerBasePageSelVo);
    }

    @ApiOperation("获取跟单员漏斗")
    @PostMapping("/funnel/follower")
    public BaseResult<Page<SysUser>> funnelFollower(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelFollower(crmCustomerBasePageSelVo);
    }

    @ApiOperation("获取当前列表分管人信息")
    @PostMapping("/charge/user")
    public BaseResult<Page<SysUser>> funnelChargeUser(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelChargeUser(crmCustomerBasePageSelVo);
    }

    @ApiOperation("部门信息")
    @PostMapping("/funnel/dept")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseFunnelService.funnelDept(crmCustomerBasePageSelVo);
    }
}
