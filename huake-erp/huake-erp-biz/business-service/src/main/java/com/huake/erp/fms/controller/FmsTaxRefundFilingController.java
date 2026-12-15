package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.filing.vo.resp.FmsTaxRefundFilingDetailRespVo;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.filing.vo.req.FilingExportReqVo;
import com.huake.erp.fms.filing.vo.req.FilingMatchReqVo;
import com.huake.erp.fms.filing.vo.req.FilingMaterialFileDeleteReqVo;
import com.huake.erp.fms.filing.vo.req.FilingPageReqVo;
import com.huake.erp.fms.filing.vo.req.WarnRuleSaveReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingFileItemVo;
import com.huake.erp.fms.filing.vo.resp.FilingMatchProgressRespVo;
import com.huake.erp.fms.filing.vo.resp.FilingMaterialRowsRespVo;
import com.huake.erp.fms.filing.vo.resp.FilingPageRespVo;
import com.huake.erp.fms.filing.vo.resp.WarnRuleRespVo;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingExportService;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMatchService;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialService;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingService;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingWarnService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 退税备案库接口。
 * 提供列表分页、详情抽屉、资料上传/删除/查看、资料匹配（异步 taskId + 进度轮询）、
 * 列表导出与备案文件 zip 导出、预警规则回显/保存、预警记录分页。
 *
 * <p>接口与数据链路对照(读代码前先看这里):</p>
 * <ul>
 *   <li>/page、/detail —— 查主表(fms_tax_refund_filing,票级登记由两个导入模块的写库事务埋点维护,
 *       见 FmsTaxRefundFilingService 类注释);列表展示列实时关联来源表取数,
 *       详情按票有无货物报关单分流(detailSource=1 复用货物报关单详情 / 2 申报明细降级);</li>
 *   <li>/material/* —— 资料弹框与上传/删除/查看:materialRows 打开时应触发资料惰性重建
 *       (FmsTaxRefundFilingMaterialSyncService.rebuild,8 类来源附件引用对齐,幽灵附件天然消除),
 *       待实现;文件引用两层挂载:资料行(filing)→文件(fileId 指向 sys_file 本体);</li>
 *   <li>/match —— 资料匹配（异步），对齐来源单据附件引用（file_source=2）；</li>
 *   <li>/export/*、/warnRule/* —— 导出与预警规则,待实现。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@RestController
@Api(tags = "退税备案库")
@RequestMapping(ApiUrlConstant.FMS + "taxRefund/filing")
public class FmsTaxRefundFilingController {

    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private FmsTaxRefundFilingMaterialService filingMaterialService;
    @Resource
    private FmsTaxRefundFilingMatchService filingMatchService;
    @Resource
    private FmsTaxRefundFilingExportService filingExportService;
    @Resource
    private FmsTaxRefundFilingWarnService filingWarnService;

    @PostMapping("/page")
    @ApiOperation("退税备案库列表分页")
    public BaseResult<Page<FilingPageRespVo>> page(@Valid @RequestBody FilingPageReqVo req) {
        return BaseResult.ofSuccess(filingService.page(req));
    }

    @PostMapping("/detail")
    @ApiOperation("退税备案库详情抽屉")
    public BaseResult<FmsTaxRefundFilingDetailRespVo> detail(@RequestParam(value = "id", required = false) Long id,
                                                       @RequestParam(value = "customsNo", required = false) String customsNo) {
        return BaseResult.ofSuccess(filingService.detail(id, customsNo));
    }

    @PostMapping("/material/rows")
    @ApiOperation("资料上传弹框行数据")
    public BaseResult<FilingMaterialRowsRespVo> materialRows(@RequestParam("customsNo") String customsNo) {
        return BaseResult.ofSuccess(filingMaterialService.materialRows(customsNo));
    }

    @PostMapping(value = "/material/upload/{materialId}")
    @ApiOperation("向资料行追加一个附件")
    @SysLog(value = "退税备案资料上传", logType = LogEnumType.UPSERT)
    public BaseResult<Object> materialUpload(@PathVariable("materialId") Long materialId,
                                             @RequestParam("file") MultipartFile file) {
        filingMaterialService.materialUpload(materialId, file);
        return BaseResult.ofSuccess();
    }

    @PostMapping("/material/file/delete")
    @ApiOperation("删除资料行文件")
    @SysLog(value = "退税备案资料文件删除", logType = LogEnumType.DEL)
    public BaseResult<Object> materialFileDelete(@Valid @RequestBody FilingMaterialFileDeleteReqVo req) {
        filingMaterialService.materialFileDelete(req);
        return BaseResult.ofSuccess();
    }

    @PostMapping("/material/files")
    @ApiOperation("报关资料查看弹框")
    public BaseResult<List<FilingFileItemVo>> materialFiles(@RequestParam("customsNo") String customsNo,
                                                            @RequestParam("materialType") FilingMaterialTypeEnum materialType) {
        return BaseResult.ofSuccess(filingMaterialService.materialFiles(customsNo, materialType));
    }

    @PostMapping("/match")
    @ApiOperation("备案资料匹配")
    @SysLog(value = "退税备案资料匹配", logType = LogEnumType.UPSERT)
    public BaseResult<String> match(@Valid @RequestBody FilingMatchReqVo req) {
        return BaseResult.ofSuccess(filingMatchService.match(req));
    }

    @PostMapping("/match/progress")
    @ApiOperation("备案资料匹配进度")
    public BaseResult<FilingMatchProgressRespVo> matchProgress(@RequestParam("taskId") String taskId) {
        return BaseResult.ofSuccess(filingMatchService.matchProgress(taskId));
    }

    @PostMapping("/export/list")
    @ApiOperation("退税备案库列表导出")
    public ResponseEntity<byte[]> exportList(@Valid @RequestBody FilingExportReqVo req) {
        byte[] content = filingExportService.exportList(req);
        String disposition = ContentDisposition.attachment()
                .filename(filingExportService.exportName(req) + ".xlsx", StandardCharsets.UTF_8)
                .build().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @PostMapping("/export/files")
    @ApiOperation("备案文件 zip 导出")
    @SysLog(value = "退税备案文件导出", logType = LogEnumType.UPSERT)
    public BaseResult<String> exportFiles(@Valid @RequestBody FilingExportReqVo req) {
        return BaseResult.ofSuccess(filingExportService.exportFiles(req));
    }

    @PostMapping("/export/files/progress")
    @ApiOperation("退税备案文件导出进度")
    public BaseResult<Map<String, Object>> exportFilesProgress(@RequestParam("taskId") String taskId) {
        return BaseResult.ofSuccess(filingExportService.exportProgress(taskId));
    }

    @PostMapping("/warnRule/detail")
    @ApiOperation("预警规则回显")
    public BaseResult<WarnRuleRespVo> warnRuleDetail() {
        return BaseResult.ofSuccess(filingWarnService.warnRuleDetail());
    }

    @PostMapping("/warnRule/save")
    @ApiOperation("保存预警规则")
    @SysLog(value = "退税备案预警规则保存", logType = LogEnumType.UPSERT)
    public BaseResult<Object> warnRuleSave(@Valid @RequestBody WarnRuleSaveReqVo req) {
        filingWarnService.warnRuleSave(req);
        return BaseResult.ofSuccess();
    }
}
