package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmCustomerPoolFunnelService;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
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
 * @since 2022-12-27
 */
@RestController
@Api(tags = "静默客户漏斗查询")
@RequestMapping(ApiUrlConstant.CRM + "customerPool/funnel")
public class CrmCustomerPoolFunnelController {

    @Resource
    private CrmCustomerPoolFunnelService crmCustomerPoolFunnelService;

    /**
     * 获取客户跟进状态
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户跟进状态
     */
    @ApiOperation("客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> traceStatus(@RequestBody CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        return crmCustomerPoolFunnelService.funnelTraceStatus(crmCustomerPoolQueryReqVo);
    }

    /**
     * 获取客户标签
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户标签
     */
    @ApiOperation("客户标签")
    @PostMapping("/customerTag")
    public BaseResult<Page<String>> customerTagNames(@RequestBody CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        return crmCustomerPoolFunnelService.funnelCustomerTagName(crmCustomerPoolQueryReqVo);
    }

    /**
     * 获取客户业务类型
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户业务类型
     */
    @ApiOperation("客户业务类型")
    @PostMapping("/business_type")
    public BaseResult<Page<String>> funnelBusinessType(@RequestBody CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        return crmCustomerPoolFunnelService.funnelBusinessType(crmCustomerPoolQueryReqVo);
    }

    @ApiOperation("客户来源")
    @PostMapping("/source")
    public BaseResult<Page<String>> source(@RequestBody CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        return crmCustomerPoolFunnelService.funnelSource(crmCustomerPoolQueryReqVo);
    }

}
