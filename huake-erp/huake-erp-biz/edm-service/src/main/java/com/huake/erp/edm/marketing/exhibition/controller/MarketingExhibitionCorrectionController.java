package com.huake.erp.edm.marketing.exhibition.controller;

import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionCorrectionService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionCorrectionSubmitReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionCorrectionSubmitRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 展会纠错接口。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/correction")
@Api(tags = "展会营销-展会纠错")
public class MarketingExhibitionCorrectionController {

    @Resource
    private MarketingExhibitionCorrectionService correctionService;

    @PostMapping("/submit")
    @ApiOperation("提交展会纠错")
    @SysLog(value = "展会营销-展会纠错提交", logType = LogEnumType.INSERT)
    public BaseResult<MarketingExhibitionCorrectionSubmitRespVo> submit(@RequestBody MarketingExhibitionCorrectionSubmitReqVo reqVo) {
        return BaseResult.ofSuccess(correctionService.submit(reqVo));
    }
}
