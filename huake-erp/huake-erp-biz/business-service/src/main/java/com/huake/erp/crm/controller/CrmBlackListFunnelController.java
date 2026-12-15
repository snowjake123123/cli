package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmBlackListFunnelService;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author jiangzc
 * @since 2022-11-30
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "blackList/funnel")
@Api(tags = "客户黑名单漏斗管理")
public class CrmBlackListFunnelController {

    @Resource
    private CrmBlackListFunnelService crmBlackListFunnelService;

    @ApiOperation("客户来源")
    @PostMapping("/source")
    public BaseResult<Page<String>> source(@RequestBody CrmBlacklistQueryReqVo crmBlackListReqVo) {
        return crmBlackListFunnelService.funnelSource(crmBlackListReqVo);
    }

    @ApiOperation("客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> traceStatus(@RequestBody CrmBlacklistQueryReqVo crmBlackListReqVo) {
        return crmBlackListFunnelService.funnelTraceStatus(crmBlackListReqVo);
    }

    @ApiOperation("客户业务类型")
    @PostMapping("/business_type")
    public BaseResult<Page<String>> businessType(@RequestBody CrmBlacklistQueryReqVo crmBlackListReqVo) {
        return crmBlackListFunnelService.funnelBusinessType(crmBlackListReqVo);
    }

    @ApiOperation("客户标签")
    @PostMapping("/customerTag")
    public BaseResult<Page<String>> customerTagNames(@RequestBody CrmBlacklistQueryReqVo crmBlackListReqVo) {
        return crmBlackListFunnelService.funnelCustomerTagName(crmBlackListReqVo);
    }

}
