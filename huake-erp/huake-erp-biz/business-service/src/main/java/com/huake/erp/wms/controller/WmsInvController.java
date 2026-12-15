package com.huake.erp.wms.controller;

import com.huake.erp.common.ImportProcess;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.inv.WmsInvBeginPeriodService;
import com.huake.erp.wms.service.inv.WmsInvImportService;
import com.huake.erp.wms.service.inv.WmsTemporaryInventorySkuSnapshotSyncService;
import com.huake.erp.wms.vo.req.WmsInvBeginPeriodSettingReqVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvBeginPeriodSettingVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.io.IOException;

/**
 * @author wangkai
 * @since 2023-09-20
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.WMS + "inv")
@Api(tags = "库存")
public class WmsInvController {

    @Resource
    private WmsInvImportService wmsInvImportService;
    @Resource
    private WmsTemporaryInventorySkuSnapshotSyncService temporaryInventorySkuSnapshotSyncService;
    @Resource
    private WmsInvBeginPeriodService wmsInvBeginPeriodService;


    /**
     * 临时同步当前组织存量产品 SKU 快照，上线后删除。
     *
     * @return 成功处理的 SKU 数量
     */
    @PostMapping("temporary/sync-inventory-sku-snapshots")
    @ApiOperation(value = "临时同步存量产品 SKU 快照（上线后删除）")
    @SysLog(value = "临时同步存量产品 SKU 快照（上线后删除）", logType = LogEnumType.UPSERT)
    public BaseResult<Integer> temporarySyncInventorySkuSnapshots() {
        return BaseResult.ofSuccess(temporaryInventorySkuSnapshotSyncService.syncCurrentOrganizationProductSkus());
    }

    @ApiOperation("久火库存导入")
    @PostMapping("jiuFire/import")
    @SysLog(value = "久火库存导入", logType = LogEnumType.INSERT)
    public BaseResult<ImportProcess> jiuFireImportFile(@RequestParam("file") MultipartFile file) throws IOException {
        return wmsInvImportService.jiuFireImportFile(file);
    }

    /**
     * 睿贝库存导入：按模板导入期初库存，数量入 WMS、零成本基线入成本域。
     *
     * @param file 导入文件
     * @return 导入进度
     */
    @ApiOperation("睿贝库存导入")
    @PostMapping("initImport")
    @SysLog(value = "睿贝库存导入", logType = LogEnumType.INSERT)
    public BaseResult<ImportProcess> importFile(@RequestParam("file") MultipartFile file) throws IOException {
        return wmsInvImportService.excelImport(file);
    }

    /**
     * 期初设置详情查询：WMS 现存库存、可用数量与历史单价变更记录。
     *
     * @param req 期初设置查询条件（SKU + 仓库列表）
     * @return 现存库存、可用数量与变更记录
     */
    @PostMapping("beginPeriod/detail")
    @ApiOperation(value = "期初设置")
    public BaseResult<WmsInvBeginPeriodSettingVo> beginPeriodDetail(@Valid @RequestBody WmsInvBeginPeriodSettingReqVo req) {
        return wmsInvBeginPeriodService.beginPeriodDetail(req);
    }

    /**
     * 期初成本设置保存：按新入库单价对剩余成本层版本追加调价并记录变更前后单价。
     *
     * @param vo 期初设置保存参数（SKU、仓库列表、新单价）
     * @return 保存结果
     */
    @PostMapping("beginPeriod/Setting")
    @ApiOperation(value = "期初保存")
    @SysLog(value = "期初设置保存", logType = LogEnumType.UPDATE)
    public BaseResult<Object> beginPeriodSetting(@Valid @RequestBody WmsInvBeginPeriodSettingVo vo) {
        return wmsInvBeginPeriodService.beginPeriodSetting(vo);
    }
}
