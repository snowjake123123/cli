package com.huake.erp.wms.migration.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairEvidenceService;
import com.huake.erp.wms.vo.req.InventoryRepairEvidenceChunkReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairEvidenceChunkRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 库存补修证据的只读有界查询入口。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.WMS + "migrations/repairs/evidence")
@Api(tags = "库存历史数据补修证据")
public class HistoricalInventoryRepairEvidenceController {
    private final HistoricalInventoryRepairEvidenceService service;

    /**
     * 原创建人鉴权后读取原审计全文的单个字节块。
     *
     * @param request 原子任务、ERP审计主键与字节范围
     * @return 最多8192个原始UTF-8字节及摘要
     */
    @PostMapping("/chunk")
    @ApiOperation(value = "分块读取库存补修完整证据", notes = "只读，不执行补修、恢复或收尾。须原根创建人、原租户及原登录组织。"
            + "传taskId子任务ID、itemId审计主键、payloadKind(0前像/1后像)、offsetBytes(默认0)、limitBytes(最多8192)。"
            + "新引用回执从WMS读取；旧ERP本地全文在数据库切块读取。每块以Base64返回，核验chunkDigest并合并原始字节，"
            + "末尾复核evidenceDigest后按UTF-8解码，不能逐块独立解码。后续块建议携带expectedDigest绑定同一份全文。"
            + "不接受前端指定租户、组织、证据引用或远程原页，不在正常页归集流程自动拉取完整证据。")
    public BaseResult<InventoryRepairEvidenceChunkRespVo> chunk(@Valid @RequestBody InventoryRepairEvidenceChunkReqVo request) {
        return BaseResult.ofSuccess(service.chunk(request));
    }
}
