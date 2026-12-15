package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmCustomerFavouriteFunnelService;
import com.huake.erp.crm.vo.req.CrmCustomerFavouriteSearchVo;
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
import java.io.Serializable;

/**
 * 我的收藏漏斗控制层
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Api(tags = "客户收藏漏斗筛选")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "favourite/funnel")
public class CrmCustomerFavouriteFunnelController implements Serializable {

    @Resource
    private CrmCustomerFavouriteFunnelService crmCustomerFavouriteFunnelService;

    @ApiOperation("获取当前列表分管人信息")
    @PostMapping("/charge/user")
    public BaseResult<Page<SysUser>> funnelChargeUser(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelChargeUser(searchVo);
    }

    @ApiOperation("获取当前列表分管人信息")
    @PostMapping("/favourite/user")
    public BaseResult<Page<SysUser>> funnelFavouriteUser(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelFavouriteUser(searchVo);
    }

    @ApiOperation("部门信息")
    @PostMapping("/dept")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelDept(searchVo);
    }

    @ApiOperation("客户来源")
    @PostMapping("/source")
    public BaseResult<Page<String>> funnelSource(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelSource(searchVo);
    }

    @ApiOperation("客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> funnelTraceStatus(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelTraceStatus(searchVo);
    }

    @ApiOperation("客户业务类型")
    @PostMapping("/business_type")
    public BaseResult<Page<String>> funnelBusinessType(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return crmCustomerFavouriteFunnelService.funnelBusinessType(searchVo);
    }

}
