package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmOpenPoolFunnelService;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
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
 * @author jiangzc
 * @since 2022-12-23
 */
@RestController
@Api(tags = "公海池漏斗筛选")
@RequestMapping(ApiUrlConstant.CRM + "openPool/funnel")
public class CrmOpenPoolFunnelController {
    @Resource
    private CrmOpenPoolFunnelService crmOpenPoolFunnelService;

    @PostMapping(value = "user")
    @ApiOperation("查询公海池原分管人漏斗筛选")
    public BaseResult<Page<SysUser>> funnelUser(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelUser(crmOpenPoolReqVo);
    }

    /**
     * 获取客户所属部门信息
     *
     * @param crmOpenPoolReqVo 请求参数
     * @return 客户来源
     */
    @ApiOperation("部门信息")
    @PostMapping("/dept")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelDept(crmOpenPoolReqVo);
    }

    @ApiOperation("客户来源")
    @PostMapping("/source")
    public BaseResult<Page<String>> source(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelSource(crmOpenPoolReqVo);
    }

    @ApiOperation("客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> traceStatus(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelTraceStatus(crmOpenPoolReqVo);
    }

    @ApiOperation("客户业务类型")
    @PostMapping("/business_type")
    public BaseResult<Page<String>> businessType(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelBusinessType(crmOpenPoolReqVo);
    }

    @ApiOperation("客户标签")
    @PostMapping("/customerTag")
    public BaseResult<Page<String>> customerTagNames(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolFunnelService.funnelCustomerTagName(crmOpenPoolReqVo);
    }
}
