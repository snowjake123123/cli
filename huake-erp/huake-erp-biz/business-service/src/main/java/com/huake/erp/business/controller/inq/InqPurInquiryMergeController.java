package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.inq.InqInquiryConversionService;
import com.huake.erp.business.service.inq.InqInquiryMergeExecuteService;
import com.huake.erp.business.service.inq.InqInquiryMergeQueryService;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeCandidatePageReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergedRecommendConvertReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergedRecommendPageReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergeCandidateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergeExecuteRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergedRecommendCandidateRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * PC 合并与本单转推荐入口。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.BIZ + "inq/pur")
@Api(tags = "采购询价单-合并与推荐")
public class InqPurInquiryMergeController {

    private final InqInquiryMergeQueryService queryService;
    private final InqInquiryMergeExecuteService executeService;
    private final InqInquiryConversionService conversionService;

    /**
     * 合并入口前置校验。
     *
     * @param inquiryId 当前采购询价单
     * @return 校验通过标志
     */
    @GetMapping("/merge/check/{inquiryId}")
    @ApiOperation("校验采购询价单是否允许合并")
    public BaseResult<Boolean> checkMerge(@PathVariable("inquiryId") Long inquiryId) {
        return BaseResult.ofSuccess(queryService.checkMerge(inquiryId));
    }

    /**
     * 校验已选来源单与保留单是否可以整批合并。
     *
     * @param request 有序来源单及保留单
     * @return 校验通过标志
     */
    @PostMapping("/merge/check")
    @ApiOperation("批量校验采购询价单合并")
    public BaseResult<Boolean> checkMergeBatch(@Valid @RequestBody InqPurInquiryMergeReqVo request) {
        return BaseResult.ofSuccess(queryService.checkMergeBatch(request));
    }

    /**
     * 预览本次合并会更新的已报价行数量。
     *
     * @param request 有序来源单及保留单
     * @return 已报价且销售可见字段发生变化的报价行数量
     */
    @PostMapping("/merge/preview")
    @ApiOperation("预览采购询价单合并变化")
    public BaseResult<Integer> preview(@Valid @RequestBody InqPurInquiryMergeReqVo request) {
        return BaseResult.ofSuccess(executeService.preview(request));
    }

    /**
     * 合并候选分页。
     *
     * @param request 本次请求
     * @return 精简业务结果
     */
    @PostMapping("/merge/candidates/page")
    @ApiOperation("合并候选分页")
    public BaseResult<Page<InqPurInquiryMergeCandidateRespVo>> candidates(@Valid @RequestBody InqPurInquiryMergeCandidatePageReqVo request) {
        return BaseResult.ofSuccess(queryService.candidates(request));
    }

    /**
     * 确认采购询价合并。
     *
     * @param request 本次请求
     * @return 精简业务结果
     */
    @PostMapping("/merge/execute")
    @ApiOperation("确认采购询价合并")
    @SysLog(value = "采购询价单-合并手动新增单", logType = LogEnumType.UPDATE)
    public BaseResult<InqPurInquiryMergeExecuteRespVo> execute(@Valid @RequestBody InqPurInquiryMergeReqVo request) {
        return BaseResult.ofSuccess(executeService.execute(request));
    }

    /**
     * 合并普通卡转推荐候选。
     *
     * @param request 本次请求
     * @return 精简业务结果
     */
    @PostMapping("/recommend/merged/candidates/page")
    @ApiOperation("合并普通卡转推荐候选")
    public BaseResult<Page<InqPurInquiryMergedRecommendCandidateRespVo>> recommendCandidates(
            @Valid @RequestBody InqPurInquiryMergedRecommendPageReqVo request) {
        return BaseResult.ofSuccess(conversionService.candidates(request));
    }

    /**
     * 合并普通卡转推荐。
     *
     * @param request 本次请求
     * @return 精简业务结果
     */
    @PostMapping("/recommend/merged/convert")
    @ApiOperation("合并普通卡转推荐")
    @SysLog(value = "采购询价单-合并普通产品转推荐", logType = LogEnumType.UPDATE)
    public BaseResult<Object> convert(@Valid @RequestBody InqPurInquiryMergedRecommendConvertReqVo request) {
        conversionService.convert(request);
        return BaseResult.ofSuccess();
    }

}
