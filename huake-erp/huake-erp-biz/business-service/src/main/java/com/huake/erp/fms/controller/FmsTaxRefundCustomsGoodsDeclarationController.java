package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsFunnelReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsPageReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportBatchDeleteReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportConfirmReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsOriginalImportReqVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsDetailRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsFunnelOptionVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsPageRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportValidateRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsOriginalMatchRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportBatchRespVo;
import com.huake.erp.fms.service.customsgoods.FmsTaxRefundCustomsGoodsImportBatchService;
import com.huake.erp.fms.service.customsgoods.FmsTaxRefundCustomsGoodsImportService;
import com.huake.erp.fms.service.customsgoods.FmsTaxRefundCustomsGoodsOriginalService;
import com.huake.erp.fms.service.customsgoods.FmsTaxRefundCustomsGoodsService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import javax.validation.Valid;

/**
 * 货物报关单接口。
 * 提供列表分页、详情抽屉、动态漏斗、单证导入（check/confirm/progress）、
 * 免勾选原件导入、导入记录分页与删除联动、26 列导出、单票原件上传/删除。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@RestController
@Api(tags = "货物报关单")
@RequestMapping(ApiUrlConstant.FMS + "taxRefund/customsGoods")
public class FmsTaxRefundCustomsGoodsDeclarationController {

    @Resource
    private FmsTaxRefundCustomsGoodsService customsGoodsService;
    @Resource
    private FmsTaxRefundCustomsGoodsImportService customsGoodsImportService;
    @Resource
    private FmsTaxRefundCustomsGoodsOriginalService customsGoodsOriginalService;
    @Resource
    private FmsTaxRefundCustomsGoodsImportBatchService customsGoodsImportBatchService;

    @PostMapping("/page")
    @ApiOperation("货物报关单列表分页")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsPageRespVo>> page(@Valid @RequestBody FmsTaxRefundCustomsGoodsPageReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.page(req));
    }

    @PostMapping("/detail/{id}")
    @ApiOperation("货物报关单详情抽屉")
    public BaseResult<FmsTaxRefundCustomsGoodsDetailRespVo> detail(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(customsGoodsService.detail(id));
    }

    @PostMapping("/funnelCurrency")
    @ApiOperation("货物报关单漏斗-币别（分页；DownListVo：id=币别基础资料ID/value=币别文本）")
    public BaseResult<Page<DownListVo>> funnelCurrency(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelCurrency(req));
    }

    @PostMapping("/funnelDealMode")
    @ApiOperation("货物报关单漏斗-成交方式（分页）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelDealMode(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelDealMode(req));
    }

    @PostMapping("/funnelTransportMode")
    @ApiOperation("漏斗选项-运输方式")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelTransportMode(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelTransportMode(req));
    }

    @PostMapping("/funnelSuperviseMode")
    @ApiOperation("漏斗选项-监管方式")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelSuperviseMode(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelSuperviseMode(req));
    }

    @PostMapping("/funnelTradeCountry")
    @ApiOperation("货物报关单漏斗-贸易国（分页）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelTradeCountry(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelTradeCountry(req));
    }

    @PostMapping("/funnelDeclareUnit")
    @ApiOperation("货物报关单漏斗-申报单位（分页）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelDeclareUnit(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelDeclareUnit(req));
    }

    @PostMapping("/funnelOperateUnit")
    @ApiOperation("货物报关单漏斗-境内收发货人（分页）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelOperateUnit(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelOperateUnit(req));
    }

    @PostMapping("/funnelOverseasConsignor")
    @ApiOperation("货物报关单漏斗-境外收发货人（分页）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsFunnelOptionVo>> funnelOverseasConsignor(@Valid @RequestBody FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return BaseResult.ofSuccess(customsGoodsService.funnelOverseasConsignor(req));
    }

    @PostMapping("/importBatch/check")
    @ApiOperation("单证导入-批量导入")
    @SysLog(value = "货物报关单批量导入", logType = LogEnumType.UPSERT)
    public BaseResult<FmsTaxRefundCustomsGoodsImportValidateRespVo> importBatchCheck(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importBatchCheck(req));
    }

    @PostMapping("/importBatch/confirm")
    @ApiOperation("单证导入-批量导入二次确认")
    @SysLog(value = "货物报关单批量导入二次确认", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importBatchConfirm(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importBatchConfirm(req));
    }

    @PostMapping("/importBatch/cancel")
    @ApiOperation("单证导入-批量导入取消")
    public BaseResult<Boolean> importBatchCancel(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importBatchCancel(req));
    }

    @PostMapping("/importSingle/check")
    @ApiOperation("单证导入-单一导入")
    @SysLog(value = "货物报关单单一导入", logType = LogEnumType.UPSERT)
    public BaseResult<FmsTaxRefundCustomsGoodsImportValidateRespVo> importSingleCheck(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importSingleCheck(req));
    }

    @PostMapping("/importSingle/confirm")
    @ApiOperation("单证导入-单一导入二次确认")
    @SysLog(value = "货物报关单单一导入二次确认", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importSingleConfirm(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importSingleConfirm(req));
    }

    @PostMapping("/importSingle/cancel")
    @ApiOperation("单证导入-单一导入取消")
    public BaseResult<Boolean> importSingleCancel(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportService.importSingleCancel(req));
    }

    @PostMapping("/importOriginal/check")
    @ApiOperation("单证导入-原件导入识别匹配（selectedIds=列表勾选票ID限定匹配范围，为空=当前组织全量）")
    public BaseResult<FmsTaxRefundCustomsGoodsOriginalMatchRespVo> importOriginalMatch(@Valid @RequestBody FmsTaxRefundCustomsGoodsOriginalImportReqVo req) {
        return BaseResult.ofSuccess(customsGoodsOriginalService.importOriginalMatch(req));
    }

    @PostMapping("/importOriginal/confirm")
    @ApiOperation("单证导入-原件导入确认（selectedIds=列表勾选票ID限定匹配范围，为空=当前组织全量）")
    @SysLog(value = "货物报关单原件导入", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importOriginalConfirm(@Valid @RequestBody FmsTaxRefundCustomsGoodsOriginalImportReqVo req) {
        return BaseResult.ofSuccess(customsGoodsOriginalService.importOriginalConfirm(req));
    }

    @PostMapping("/original/delete")
    @ApiOperation("详情-删除单证原件附件（通用附件结构：objId=报关单主键，deleteIdList=附件relatedId集合；物理删关联关系，文件本体保留）")
    @SysLog(value = "货物报关单删除单证原件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteOriginal(@RequestBody BizFileReq req) {
        customsGoodsOriginalService.deleteOriginalRelated(req);
        return BaseResult.ofSuccess();
    }

    @PostMapping("/importRecord/page")
    @ApiOperation("单证导入-导入记录分页（批量/单一/原件三类批次）")
    public BaseResult<Page<FmsTaxRefundCustomsGoodsImportBatchRespVo>> importRecordPage(@Valid @RequestBody PageVO req) {
        return BaseResult.ofSuccess(customsGoodsImportBatchService.batchPage(req));
    }

    @PostMapping("/importRecord/delete")
    @ApiOperation("单证导入-删除导入记录批次（联动删除未被覆盖数据，备案库已引用批次阻断）")
    @SysLog(value = "货物报关单导入批次删除", logType = LogEnumType.DEL)
    public BaseResult<FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo> importRecordDelete(@Valid @RequestBody FmsTaxRefundCustomsGoodsImportBatchDeleteReqVo req) {
        return BaseResult.ofSuccess(customsGoodsImportBatchService.batchDelete(req));
    }

    @PostMapping("/export")
    @ApiOperation("货物报关单列表导出（筛选条件与 /page 同构，无分页全量导出；ids 非空时仅导出所选；流式返回 xlsx）")
    @SysLog(value = "货物报关单列表导出", logType = LogEnumType.QUERY)
    public void export(@Valid @RequestBody FmsTaxRefundCustomsGoodsPageReqVo req, HttpServletResponse response) throws IOException {
        customsGoodsService.export(req, response);
    }

}
