package com.huake.erp.system.controller.logistics;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.buildin.MLogisticsCompanyInfo;
import com.huake.erp.model.system.vo.req.SysLogisticsTrackRecordReqVo;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyCourierResponse;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyResponse;
import com.huake.erp.model.system.vo.resp.SysLogisticsTrackRecordRespVo;
import com.huake.erp.system.service.logistics.SysLogisticsQueryService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 物流查询接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-15
 */
@Api(tags = "物流查询接口")
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "logistics")
public class SysLogisticsQueryController {

    @Resource
    private SysLogisticsQueryService sysLogisticsQueryService;

    @ApiOperation("物流查询接口")
    @PostMapping("/query")
    public BaseResult<List<ExpressageCompanyCourierResponse>> queryExpressage(@RequestBody List<SysLogisticsTrackRecordReqVo> reqVOs) {
        return BaseResult.ofSuccess(sysLogisticsQueryService.queryExpressage(reqVOs));
    }

    @ApiOperation("快递100公司查询")
    @PostMapping("/query/company")
    public BaseResult<List<ExpressageCompanyResponse>> query100CompanyName(@RequestBody List<String> numbers) {
        return BaseResult.ofSuccess(sysLogisticsQueryService.query100CompanyName(numbers));
    }

    @ApiOperation("系统内置快递公司查询")
    @PostMapping("/builtin/company")
    public BaseResult<Page<MLogisticsCompanyInfo>> queryBuiltInCompanyName(@RequestBody PageVO pageVO) {
        return BaseResult.ofSuccess(sysLogisticsQueryService.queryBuiltInCompanyName(pageVO));
    }

    @ApiOperation("快递历史记录查询")
    @PostMapping("/track/record")
    public BaseResult<List<SysLogisticsTrackRecordRespVo>> queryTrackRecord(@RequestBody List<String> numbers) {
        return BaseResult.ofSuccess(sysLogisticsQueryService.queryTrackRecord(numbers));
    }

}
