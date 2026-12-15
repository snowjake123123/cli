package com.huake.erp.report.controller;

import com.huake.erp.crm.vo.req.CrmDistributionStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmDistributionStatisticVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.CrmDistributionStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户分布分析报表统计
 *
 * @author lw
 * @since 2025-04-21
 **/
@RestController
@Api(tags = "客户分布分析报表统计")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.CRM + "distribution")
public class CrmDistributionStatisticController {

    @Resource
    private CrmDistributionStatisticService crmDistributionStatisticService;

    /**
     * 国外客户-地区分布（除中国外）
     *
     * @param reqVo 请求参数
     * @return 邮件数量
     */
    @ApiOperation("国外客户-地区分布（除中国外）")
    @PostMapping("foreign/region")
    public BaseResult<List<CrmDistributionStatisticVo>> foreignRegion(
            @RequestBody CrmDistributionStatisticReqVo reqVo) {
        return BaseResult.ofSuccess(crmDistributionStatisticService.foreignRegion(reqVo));
    }


    /**
     * 国外客户-国家分布（除中国外）
     *
     * @param reqVo 请求参数
     * @return 客户统计
     */
    @ApiOperation("国外客户-国家分布（除中国外）")
    @PostMapping("foreign/country")
    public BaseResult<List<CrmDistributionStatisticVo>> foreignCountry(
            @RequestBody CrmDistributionStatisticReqVo reqVo) {
        return BaseResult.ofSuccess(crmDistributionStatisticService.foreignCountry(reqVo));
    }

    /**
     * 国内客户-省市分布
     *
     * @param reqVo 查询条件
     */
    @ApiOperation("国内客户-省市分布")
    @PostMapping("china/state")
    public BaseResult<List<CrmDistributionStatisticVo>> chinaState(
            @RequestBody CrmDistributionStatisticReqVo reqVo) {
        return BaseResult.ofSuccess(crmDistributionStatisticService.chinaState(reqVo));
    }
}
