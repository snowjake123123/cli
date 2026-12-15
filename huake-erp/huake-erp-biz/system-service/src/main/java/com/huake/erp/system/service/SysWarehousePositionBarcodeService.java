package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.zxing.BarcodeFormat;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehousePositionBarcode;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.model.system.enums.WarehousePositionBarcodeGenerateModeEnum;
import com.huake.erp.model.system.enums.WarehousePositionBarcodeObjectTypeEnum;
import com.huake.erp.model.system.vo.req.WarehousePositionBarcodePrintListReqVo;
import com.huake.erp.model.system.vo.req.WarehousePositionBarcodeScanReqVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodeGenerateRespVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodePrintListRespVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodeScanRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysWarehousePositionBarcodeMapper;
import com.huake.erp.system.util.BarcodeLabelPdfUtil;
import com.huake.erp.system.util.BarcodeLabelRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓库/仓位位置条码服务。
 * <p>条码 = 对象类型前缀 + 业务编码（仓库前缀 WH、仓位前缀 POS），CODE128 一维条码；
 * 新增仓库/仓位时按对象状态生成，停用时同步停用，删除时物理删除。</p>
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Slf4j
@Service
public class SysWarehousePositionBarcodeService extends ServiceImpl<SysWarehousePositionBarcodeMapper, SysWarehousePositionBarcode> {

    /** 仓库条码前缀：启用仓位管理 */
    private static final String BARCODE_PREFIX_WAREHOUSE = "WH";
    /** 仓库条码前缀：禁用仓位管理 */
    private static final String BARCODE_PREFIX_WAREHOUSE_NO_POSITION = "WN";
    /** 仓位条码前缀 */
    private static final String BARCODE_PREFIX_POSITION = "POS";
    /** 位置条码标签 PDF 下载文件名（不含中文，避免响应头编码问题） */
    private static final String PDF_FILE_NAME = "warehouse_position_barcode_print.pdf";

    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private SysWarehousePositionService sysWarehousePositionService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;
    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;

    /**
     * 历史补齐全部租户仓库/仓位位置条码（一次性迁移动作，可重复执行）。
     * <p>无入参：一次调用同时补齐全部租户的仓库与仓位缺失条码，条码按各对象自身的租户与组织归属生成；
     * 对象已有任意状态（启用或停用）条码记录时直接跳过，不生成、不改动既有条码；
     * 无条码记录的对象按当前启停状态补齐——禁用或逻辑删除对象补停用条码，
     * 仓位管理禁用的仓库下仓位条码一律补停用（与切换仓位管理的联动口径一致）。</p>
     * <p>跨租户说明：迁移期间通过 {@link TenantIgnoreContext} 临时关闭租户过滤，
     * 存在性判断按「组织 + 对象」隔离（条码值唯一键按租户+组织隔离，跨组织允许重码）。</p>
     *
     * @return 仓库与仓位各自的新建与跳过数量（全租户合计）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public BaseResult<WarehousePositionBarcodeGenerateRespVo> backfillBarcodes() {
        log.info("仓库/仓位位置条码历史补齐开始(全租户): 操作人={}", SecurityUtil.getSimpleUser().getUserId());
        // 一次性迁移需覆盖所有租户：临时关闭租户过滤，结束时恢复原状态
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            // 1. 迁移必须覆盖逻辑删除但仍可能被历史事实引用的仓库；普通业务查询仍保持逻辑删除过滤。
            List<SysWarehouse> warehouses = baseMapper.selectAllWarehousesForMigrationBackfill();
            List<SysWarehousePositionBarcode> warehouseObjects = warehouses.stream()
                    .map(item -> {
                        Integer barcodeStatus = Objects.equals(item.getDeleteFlag(), 1)
                                ? EnableDisableEnum.DISABLE.getValue() : item.getWarehouseStatus();
                        SysWarehousePositionBarcode object = buildBarcodeObject(
                                WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(),
                                item.getWarehouseId(), item.getWarehouseCode(), item.getPositionManagement(),
                                barcodeStatus, null);
                        object.setTenantId(item.getTenantId());
                        object.setOrgId(item.getOrgId());
                        return object;
                    })
                    .collect(Collectors.toList());
            int warehouseGenerated = insertMissingBarcodes(warehouseObjects,
                    WarehousePositionBarcodeGenerateModeEnum.BACKFILL.getValue());

            // 2. 组装仓位条码对象并补齐：仓库与仓位分批处理（补齐查询按单一对象类型进行）
            List<SysWarehousePositionBarcode> positionObjects = buildBackfillPositionObjects(warehouses);
            int positionGenerated = insertMissingBarcodes(positionObjects,
                    WarehousePositionBarcodeGenerateModeEnum.BACKFILL.getValue());

            // 3. 汇总返回：跳过数 = 对象总数 - 新建数
            WarehousePositionBarcodeGenerateRespVo result = new WarehousePositionBarcodeGenerateRespVo();
            result.setWarehouseGeneratedCount(warehouseGenerated);
            result.setWarehouseSkippedCount(warehouseObjects.size() - warehouseGenerated);
            result.setPositionGeneratedCount(positionGenerated);
            result.setPositionSkippedCount(positionObjects.size() - positionGenerated);
            log.info("仓库/仓位位置条码历史补齐完成(全租户): 仓库新建={}, 仓库跳过={}, 仓位新建={}, 仓位跳过={}",
                    warehouseGenerated, warehouseObjects.size() - warehouseGenerated,
                    positionGenerated, positionObjects.size() - positionGenerated);
            return BaseResult.ofSuccess(result);
        } finally {
            // 恢复租户过滤状态，避免影响同线程后续请求
            if (previousTenantIgnore) {
                TenantIgnoreContext.setIgnore(true);
            } else {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 历史迁移废弃时物理清空全部位置条码（全租户口径，可重复执行）。
     * <p>废弃迁移批次后条码表回到未初始化状态，下次历史补齐按当时的仓库/仓位编码全量重建，
     * 避免编码变更后残留旧编码条码导致补齐跳过、迁移条码门禁无法闭合；
     * 清空到重新补齐之间条码打印与移动端扫码不可用。独立事务先提交，与补齐动作对称。</p>
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void purgeForMigrationDiscard() {
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            int deleted = baseMapper.physicalDeleteAllForMigrationDiscard();
            log.info("历史迁移废弃清空位置条码(全租户): 删除行数={}", deleted);
        } finally {
            // 恢复租户过滤状态，避免影响同线程后续请求
            if (previousTenantIgnore) {
                TenantIgnoreContext.setIgnore(true);
            } else {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 仓库/仓位位置条码打印列表分页：返回勾选对象下启用状态的有效位置条码，
     * 仓库行带仓库名称，仓位行带所属仓库名称与仓位编码。
     * <p>不做对象存在性整批校验：对象停用时其条码已置停用，删除对象时条码已物理删除，分页自然查不到，
     * 勾选对象中仅部分有条码时只返回有条码的行；名称查不到时返回 null。</p>
     *
     * @param req 打印列表请求
     * @return 位置条码打印列表分页
     */
    public BaseResult<Page<WarehousePositionBarcodePrintListRespVo>> pagePrintableBarcodes(
            WarehousePositionBarcodePrintListReqVo req) {
        if (invalidPrintRequest(req)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 分页查询有效条码：仅当前组织、启用状态、未逻辑删除
        Page<SysWarehousePositionBarcode> barcodePage = page(new Page<>(req.getPageNum(), req.getPageSize()),
                buildPrintableQuery(req, user.getOrgId()));
        if (barcodePage.getTotal() == 0) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_PRINT_LIST_EMPTY);
        }
        Page<WarehousePositionBarcodePrintListRespVo> responsePage =
                new Page<>(barcodePage.getCurrent(), barcodePage.getSize(), barcodePage.getTotal());
        responsePage.setRecords(toPrintableRows(req.getObjectType(), barcodePage.getRecords()));
        return BaseResult.ofSuccess(responsePage);
    }

    /**
     * 仓库/仓位位置条码打印 PDF 全量数据：与打印列表同条件（当前组织、启用状态、未逻辑删除），不分页取全部勾选对象。
     * <p>PDF 下载无 BaseResult 包装，入参非法或数据为空时直接抛业务异常。</p>
     *
     * @param req 打印列表请求（objectType 1仓库 2仓位 + objectIds）
     * @return 位置条码打印行集合，顺序与打印列表一致
     */
    public List<WarehousePositionBarcodePrintListRespVo> listPrintableBarcodes(
            WarehousePositionBarcodePrintListReqVo req) {
        if (invalidPrintRequest(req)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<SysWarehousePositionBarcode> records = list(buildPrintableQuery(req, user.getOrgId()));
        if (records.isEmpty()) {
            throw new ServiceException(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_PRINT_LIST_EMPTY);
        }
        return toPrintableRows(req.getObjectType(), records);
    }

    /**
     * 下载仓库/仓位位置条码标签 PDF。
     * <p>标签从上到下为 条码图片 → 条码号 → 名称行（仓库 = 仓库名称；仓位 = 仓库名称-仓位编码），
     * 条码图片统一按 CODE128 渲染，标签间虚线分隔、按剩余空间动态分页铺满整页
     * （面向一卷条码专用纸连续打印）；数据范围与打印列表完全一致；
     * 名称行不做长度限制，超长由 PDF 在标签宽度内自动换行。</p>
     *
     * @param req      打印列表请求（objectType 1仓库 2仓位 + objectIds，分页参数忽略）
     * @param response HTTP 响应
     */
    public void downloadPrintPdf(WarehousePositionBarcodePrintListReqVo req, HttpServletResponse response) {
        // 1. 全量查询打印数据（入参非法或数据为空时抛业务异常，未写响应头可正常返回错误 JSON）
        List<WarehousePositionBarcodePrintListRespVo> rows = listPrintableBarcodes(req);
        log.info("仓库/仓位位置条码标签PDF下载: 对象类型={}, 条码数量={}", req.getObjectType(), rows.size());

        // 2. 组装标签行：条码内容（CODE128）+ 名称行（仓库=仓库名称；仓位=仓库名称-仓位编码，原样输出）
        List<BarcodeLabelRow> labelRows = new ArrayList<>(rows.size());
        for (WarehousePositionBarcodePrintListRespVo row : rows) {
            BarcodeLabelRow labelRow = new BarcodeLabelRow();
            labelRow.setBarcodeContent(row.getBarcode());
            labelRow.setBarcodeFormat(BarcodeFormat.CODE_128);
            List<String> nameLines = new ArrayList<>(1);
            String nameLine = buildNameLine(row);
            if (StrUtil.isNotBlank(nameLine)) {
                nameLines.add(nameLine);
            }
            labelRow.setNameLines(nameLines);
            labelRows.add(labelRow);
        }

        // 3. 渲染 PDF 并写入响应流
        BarcodeLabelPdfUtil.writeLabelPdf(response, PDF_FILE_NAME, labelRows);
        log.info("仓库/仓位位置条码标签PDF下载完成: 对象类型={}, 条码数量={}", req.getObjectType(), rows.size());
    }

    /**
     * 移动端扫仓位条码查询仓位：返回所属仓库、区域、货架与仓位信息。
     * <p>仅认仓位条码：扫到仓库条码、条码停用（仓位停用会同步停用条码）、仓位不属于当前入库仓库时直接报错；
     * 扫码只查当前组织未删除的条码记录。</p>
     *
     * @param req 扫码请求（条码内容 + 当前入库单仓库 ID）
     * @return 仓位层级信息
     */
    public BaseResult<WarehousePositionBarcodeScanRespVo> scanPosition(WarehousePositionBarcodeScanReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SysWarehousePositionBarcode barcode = getOne(new LambdaQueryWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getOrgId, user.getOrgId())
                .eq(SysWarehousePositionBarcode::getBarcode, req.getBarcode().strip())
                .eq(SysWarehousePositionBarcode::getDeleteFlag, 0));
        if (barcode == null) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_NOT_FOUND);
        }
        if (!Objects.equals(WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), barcode.getObjectType())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_NOT_POSITION);
        }
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), barcode.getStatus())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_POSITION_DISABLED);
        }
        SysWarehousePosition position = sysWarehousePositionService.getById(barcode.getObjectId());
        if (position == null) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_NOT_EXISTS);
        }
        if (!Objects.equals(req.getWarehouseId(), position.getWarehouseId())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_WAREHOUSE_MISMATCH);
        }
        return BaseResult.ofSuccess(assembleScanRespVo(position));
    }

    /**
     * 组装扫码结果：仓库/区域/货架取当前主数据，仓库名称走国际化口径；查不到的对象字段留空兜底。
     */
    private WarehousePositionBarcodeScanRespVo assembleScanRespVo(SysWarehousePosition position) {
        WarehousePositionBarcodeScanRespVo respVo = new WarehousePositionBarcodeScanRespVo();
        respVo.setPositionId(position.getId());
        respVo.setPositionCode(position.getPositionCode());
        respVo.setLayer(position.getLayer());
        SysWarehouse warehouse = sysWarehouseService.getById(position.getWarehouseId());
        if (warehouse != null) {
            respVo.setWarehouseId(warehouse.getWarehouseId());
            respVo.setWarehouseCode(warehouse.getWarehouseCode());
            respVo.setWarehouseName(sysWarehouseI18nConvertService
                    .getWarehouseNameMap(List.of(position.getWarehouseId())).get(position.getWarehouseId()));
        }
        SysWarehouseArea area = sysWarehouseAreaService.getById(position.getWarehouseAreaId());
        if (area != null) {
            respVo.setWarehouseAreaId(area.getWarehouseAreaId());
            respVo.setAreaCode(area.getAreaCode());
            respVo.setAreaName(area.getAreaName());
        }
        SysWarehouseShelf shelf = sysWarehouseShelfService.getById(position.getWarehouseShelfId());
        if (shelf != null) {
            respVo.setWarehouseShelfId(shelf.getWarehouseShelfId());
            respVo.setShelfCode(shelf.getShelfCode());
            respVo.setShelfName(shelf.getShelfName());
        }
        return respVo;
    }

    /**
     * 组装名称行：仓库行取仓库名称，仓位行拼接 仓库名称-仓位编码。
     */
    private String buildNameLine(WarehousePositionBarcodePrintListRespVo row) {
        if (StrUtil.isNotBlank(row.getPositionCode())) {
            // 仓位行：仓库名称-仓位编码
            return StrUtil.nullToEmpty(row.getWarehouseName()) + "-" + row.getPositionCode();
        }
        return row.getWarehouseName();
    }

    /**
     * 打印请求校验：对象类型合法且勾选对象 ID 不重复。
     */
    private boolean invalidPrintRequest(WarehousePositionBarcodePrintListReqVo req) {
        return !WarehousePositionBarcodeObjectTypeEnum.checkValue(req.getObjectType())
                || req.getObjectIds().stream().distinct().count() != req.getObjectIds().size();
    }

    /**
     * 构建可打印条码查询条件：当前组织 + 对象类型 + 勾选对象 + 启用状态 + 未逻辑删除。
     */
    private LambdaQueryWrapper<SysWarehousePositionBarcode> buildPrintableQuery(
            WarehousePositionBarcodePrintListReqVo req, Long orgId) {
        return new LambdaQueryWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getOrgId, orgId)
                .eq(SysWarehousePositionBarcode::getObjectType, req.getObjectType())
                .in(SysWarehousePositionBarcode::getObjectId, req.getObjectIds())
                .eq(SysWarehousePositionBarcode::getStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(SysWarehousePositionBarcode::getDeleteFlag, 0)
                .orderByAsc(SysWarehousePositionBarcode::getObjectId)
                .orderByAsc(SysWarehousePositionBarcode::getId);
    }

    /**
     * 组装打印行：仓库行带国际化仓库名称，仓位行带仓位编码与所属仓库名称。
     */
    private List<WarehousePositionBarcodePrintListRespVo> toPrintableRows(Integer objectType,
            List<SysWarehousePositionBarcode> records) {
        List<Long> objectIds = records.stream()
                .map(SysWarehousePositionBarcode::getObjectId).distinct().toList();
        List<WarehousePositionBarcodePrintListRespVo> rows = new ArrayList<>(records.size());
        if (Objects.equals(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), objectType)) {
            // 仓库行：名称 = 仓库名称 + 内置仓库国际化
            Map<Long, String> warehouseNames = sysWarehouseI18nConvertService.getWarehouseNameMap(objectIds);
            records.forEach(item -> rows.add(toWarehouseRow(item, warehouseNames)));
        } else {
            // 仓位行：仓位编码取对象表当前值，仓库名称取所属仓库
            Map<Long, SysWarehousePosition> positions = sysWarehousePositionService.listByIds(objectIds).stream()
                    .collect(Collectors.toMap(SysWarehousePosition::getId, p -> p, (a, b) -> a));
            List<Long> warehouseIds = positions.values().stream()
                    .map(SysWarehousePosition::getWarehouseId).distinct().toList();
            Map<Long, String> warehouseNames = sysWarehouseI18nConvertService.getWarehouseNameMap(warehouseIds);
            records.forEach(item -> rows.add(toPositionRow(item, positions, warehouseNames)));
        }
        return rows;
    }

    /**
     * 组装仓库打印行。
     */
    private WarehousePositionBarcodePrintListRespVo toWarehouseRow(SysWarehousePositionBarcode item,
            Map<Long, String> warehouseNames) {
        WarehousePositionBarcodePrintListRespVo vo = new WarehousePositionBarcodePrintListRespVo();
        vo.setBarcodeId(item.getId());
        vo.setBarcode(item.getBarcode());
        vo.setObjectType(item.getObjectType());
        vo.setObjectId(item.getObjectId());
        vo.setWarehouseName(warehouseNames.get(item.getObjectId()));
        return vo;
    }

    /**
     * 组装仓位打印行：仓位编码与所属仓库名称查不到时置空。
     */
    private WarehousePositionBarcodePrintListRespVo toPositionRow(SysWarehousePositionBarcode item,
            Map<Long, SysWarehousePosition> positions, Map<Long, String> warehouseNames) {
        WarehousePositionBarcodePrintListRespVo vo = new WarehousePositionBarcodePrintListRespVo();
        vo.setBarcodeId(item.getId());
        vo.setBarcode(item.getBarcode());
        vo.setObjectType(item.getObjectType());
        vo.setObjectId(item.getObjectId());
        SysWarehousePosition position = positions.get(item.getObjectId());
        vo.setPositionCode(position == null ? null : position.getPositionCode());
        vo.setWarehouseName(position == null ? null : warehouseNames.get(position.getWarehouseId()));
        return vo;
    }

    /**
     * 新增仓库后自动生成位置条码（与仓库保存同事务）。
     *
     * @param warehouse 已保存的仓库
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateForNewWarehouse(SysWarehouse warehouse) {
        if (warehouse == null || warehouse.getWarehouseId() == null) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SysWarehousePositionBarcode object = buildBarcodeObject(
                WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), warehouse.getWarehouseId(),
                warehouse.getWarehouseCode(), warehouse.getPositionManagement(), warehouse.getWarehouseStatus(), null);
        ensureBarcodes(List.of(object), user, WarehousePositionBarcodeGenerateModeEnum.AUTO_CREATE.getValue());
    }

    /**
     * 新增仓位后自动生成位置条码（与仓位保存同事务）。
     *
     * @param positions 已保存的仓位集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateForNewPositions(List<SysWarehousePosition> positions) {
        if (CollUtil.isEmpty(positions)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 仓位条码需携带仓库编码，批量取所属仓库编码
        Map<Long, String> warehouseCodeMap = loadWarehouseCodeMap(positions.stream()
                .filter(Objects::nonNull)
                .map(SysWarehousePosition::getWarehouseId)
                .distinct().toList());
        List<SysWarehousePositionBarcode> objects = positions.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getId() != null)
                .map(item -> buildBarcodeObject(WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(),
                        item.getId(), item.getPositionCode(), null, item.getStatus(),
                        warehouseCodeMap.get(item.getWarehouseId())))
                .toList();
        ensureBarcodes(objects, user, WarehousePositionBarcodeGenerateModeEnum.AUTO_CREATE.getValue());
    }

    /**
     * 批量停用对象的位置条码（对象停用时调用，条码保留用于重新启用）。
     *
     * @param objectType 对象类型：1 仓库 2 仓位
     * @param objectIds  对象 ID 集合
     */
    public void disableByObjectIds(Integer objectType, List<Long> objectIds) {
        if (CollUtil.isEmpty(objectIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        update(new LambdaUpdateWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getOrgId, user.getOrgId())
                .eq(SysWarehousePositionBarcode::getObjectType, objectType)
                .in(SysWarehousePositionBarcode::getObjectId, objectIds)
                .eq(SysWarehousePositionBarcode::getStatus, EnableDisableEnum.ENABLE.getValue())
                .set(SysWarehousePositionBarcode::getStatus, EnableDisableEnum.DISABLE.getValue()));
    }

    /**
     * 批量同步对象条码状态：按对象启用状态创建、恢复或停用条码。
     *
     * @param objectType 对象类型：1 仓库 2 仓位
     * @param objectIds  对象 ID 集合
     */
    public void enableByObjectIds(Integer objectType, List<Long> objectIds) {
        if (CollUtil.isEmpty(objectIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<SysWarehousePositionBarcode> objects = loadObjects(objectType, objectIds, user);
        ensureBarcodes(objects, user, WarehousePositionBarcodeGenerateModeEnum.AUTO_CREATE.getValue());
    }

    /**
     * 物理删除对象对应的全部条码记录。
     *
     * @param objectType 对象类型：1 仓库 2 仓位
     * @param objectIds  对象 ID 集合
     */
    public void deleteByObjectIds(Integer objectType, List<Long> objectIds) {
        if (CollUtil.isEmpty(objectIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<Long> barcodeIds = list(new LambdaQueryWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getOrgId, user.getOrgId())
                .eq(SysWarehousePositionBarcode::getObjectType, objectType)
                .in(SysWarehousePositionBarcode::getObjectId, objectIds)
                .select(SysWarehousePositionBarcode::getId))
                .stream()
                .map(SysWarehousePositionBarcode::getId)
                .toList();
        if (CollUtil.isNotEmpty(barcodeIds)) {
            // 删除对象时同步物理删除条码，避免残留历史条码占用全生命周期唯一条码值。
            baseMapper.physicalBatchDelete(barcodeIds);
        }
    }

    /**
     * 仓库启用仓位管理切换后刷新条码：仓库条码按新状态换码，该仓库下仓位条码停用或恢复。
     *
     * @param warehouse 切换后的仓库（positionManagement 已是新值）
     */
    public void refreshByPositionManagementSwitch(SysWarehouse warehouse) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 停用仓库旧条码（WH/WN 互切），再按新状态生成新条码；切换回时复用同前缀历史条码
        disableByObjectIds(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(),
                List.of(warehouse.getWarehouseId()));
        ensureBarcodes(List.of(buildBarcodeObject(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(),
                warehouse.getWarehouseId(), warehouse.getWarehouseCode(), warehouse.getPositionManagement(),
                warehouse.getWarehouseStatus(), null)), user,
                WarehousePositionBarcodeGenerateModeEnum.AUTO_CREATE.getValue());
        refreshPositionsByWarehouse(warehouse.getWarehouseId(), warehouse.getPositionManagement());
    }

    /**
     * 联动该仓库下仓位条码：禁用仓位管理时停用，启用仓位管理时恢复启用态仓位的历史条码。
     *
     * @param warehouseId        仓库 ID
     * @param positionManagement 切换后的仓位管理状态：0 启用 1 禁用
     */
    private void refreshPositionsByWarehouse(Long warehouseId, Integer positionManagement) {
        List<SysWarehousePosition> positions = sysWarehousePositionService.list(
                new LambdaQueryWrapper<SysWarehousePosition>().eq(SysWarehousePosition::getWarehouseId, warehouseId));
        List<Long> enabledPositionIds = positions.stream()
                .filter(item -> Objects.equals(EnableDisableEnum.ENABLE.getValue(), item.getStatus()))
                .map(SysWarehousePosition::getId)
                .toList();
        if (CollUtil.isEmpty(enabledPositionIds)) {
            return;
        }
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), positionManagement)) {
            enableByObjectIds(WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), enabledPositionIds);
        } else {
            disableByObjectIds(WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), enabledPositionIds);
        }
    }

    /**
     * 批量确保对象存在条码，并使条码状态与对象启用状态一致。
     *
     * @param objects      条码对象集合
     * @param user         当前用户
     * @param generateMode 生成方式
     * @return 实际创建或状态同步的条码数量
     */
    private int ensureBarcodes(List<SysWarehousePositionBarcode> objects, SimpleUserInfo user, Integer generateMode) {
        if (CollUtil.isEmpty(objects)) {
            return 0;
        }
        List<SysWarehousePositionBarcode> validObjects = objects.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getObjectId() != null && item.getObjectCode() != null)
                .toList();
        if (CollUtil.isEmpty(validObjects)) {
            return 0;
        }

        Integer objectType = validObjects.get(0).getObjectType();
        List<Long> objectIds = validObjects.stream()
                .map(SysWarehousePositionBarcode::getObjectId).distinct().toList();
        List<String> expectedBarcodes = validObjects.stream()
                .map(SysWarehousePositionBarcode::getBarcode).distinct().toList();
        List<SysWarehousePositionBarcode> existing = list(new LambdaQueryWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getOrgId, user.getOrgId())
                .eq(SysWarehousePositionBarcode::getObjectType, objectType)
                .eq(SysWarehousePositionBarcode::getDeleteFlag, 0)
                .in(SysWarehousePositionBarcode::getStatus,
                        List.of(EnableDisableEnum.ENABLE.getValue(), EnableDisableEnum.DISABLE.getValue()))
                .and(wrapper -> wrapper.in(SysWarehousePositionBarcode::getObjectId, objectIds)
                        .or().in(SysWarehousePositionBarcode::getBarcode, expectedBarcodes)));
        Map<Long, SysWarehousePositionBarcode> activeByObjectId = existing.stream()
                .filter(item -> Objects.equals(EnableDisableEnum.ENABLE.getValue(), item.getStatus()))
                .collect(Collectors.toMap(SysWarehousePositionBarcode::getObjectId, item -> item, (a, b) -> a));
        Map<String, SysWarehousePositionBarcode> historicalByBarcode = existing.stream()
                .filter(item -> Objects.equals(EnableDisableEnum.DISABLE.getValue(), item.getStatus()))
                .collect(Collectors.toMap(SysWarehousePositionBarcode::getBarcode, item -> item, (a, b) -> a));

        List<SysWarehousePositionBarcode> stateSyncBatch = new ArrayList<>();
        List<SysWarehousePositionBarcode> insertBatch = new ArrayList<>();
        for (SysWarehousePositionBarcode object : validObjects) {
            boolean enabled = Objects.equals(EnableDisableEnum.ENABLE.getValue(), object.getStatus());
            SysWarehousePositionBarcode active = activeByObjectId.get(object.getObjectId());
            if (active != null) {
                if (!enabled) {
                    active.setStatus(EnableDisableEnum.DISABLE.getValue());
                    stateSyncBatch.add(active);
                }
                continue;
            }
            String expectedBarcode = object.getBarcode();
            SysWarehousePositionBarcode historical = historicalByBarcode.get(expectedBarcode);
            if (historical != null) {
                Integer expectedStatus = object.getStatus();
                if (Objects.equals(historical.getObjectId(), object.getObjectId())
                        && Objects.equals(historical.getObjectCode(), object.getObjectCode())
                        && Objects.equals(historical.getStatus(), expectedStatus)) {
                    continue;
                }
                historical.setObjectId(object.getObjectId());
                historical.setObjectCode(object.getObjectCode());
                historical.setStatus(expectedStatus);
                stateSyncBatch.add(historical);
                continue;
            }
            SysWarehousePositionBarcode barcode = new SysWarehousePositionBarcode();
            barcode.setId(IdWorker.getId());
            barcode.setOrgId(user.getOrgId());
            barcode.setTenantId(user.getTenantId());
            barcode.setObjectType(object.getObjectType());
            barcode.setObjectId(object.getObjectId());
            barcode.setBarcode(expectedBarcode);
            barcode.setObjectCode(object.getObjectCode());
            barcode.setGenerateMode(generateMode);
            barcode.setStatus(object.getStatus());
            barcode.setVersion(0L);
            insertBatch.add(barcode);
        }
        if (CollUtil.isNotEmpty(stateSyncBatch)) {
            int updated = baseMapper.batchSyncStateAndRebind(stateSyncBatch, user.getOrgId(), user.getUserId());
            if (updated != stateSyncBatch.size()) {
                throw new ServiceException(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_DUPLICATE);
            }
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            baseMapper.insertBatchSomeColumn(insertBatch);
        }
        return stateSyncBatch.size() + insertBatch.size();
    }

    /**
     * 仅为没有任何条码记录的对象批量插入新条码，保证补齐动作可重复执行（全租户口径）。
     * <p>需在 {@link TenantIgnoreContext} 忽略租户的上下文中调用：存在性查询按「组织 + 对象」判断已有记录
     * （条码值唯一键按租户+组织隔离，跨组织允许重码），新插入条码的租户与组织取对象自身归属；
     * 对象已有任意状态（启用或停用）条码记录时直接跳过，不生成、不改动既有条码；
     * 条码值命中唯一索引冲突时按条码重复业务错误返回。</p>
     *
     * @param objects      期望条码对象集合（同一对象类型，携带各自租户/组织归属）
     * @param generateMode 生成方式
     * @return 实际新插入的条码数
     */
    private int insertMissingBarcodes(List<SysWarehousePositionBarcode> objects, Integer generateMode) {
        List<SysWarehousePositionBarcode> validObjects = objects.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getObjectId() != null && item.getObjectCode() != null)
                .filter(item -> item.getOrgId() != null && item.getTenantId() != null)
                .toList();
        if (CollUtil.isEmpty(validObjects)) {
            return 0;
        }
        // 全租户加载该对象类型全部未删除条码记录，按「租户+组织+对象」汇总已有记录。
        // 不得只使用组织和对象主键，否则不同租户复用同一组 ID 时会被错误跳过。
        Set<String> existingObjectKeys = list(new LambdaQueryWrapper<SysWarehousePositionBarcode>()
                .eq(SysWarehousePositionBarcode::getObjectType, validObjects.get(0).getObjectType())
                .eq(SysWarehousePositionBarcode::getDeleteFlag, 0)
                .select(SysWarehousePositionBarcode::getTenantId, SysWarehousePositionBarcode::getOrgId,
                        SysWarehousePositionBarcode::getObjectId))
                .stream()
                .map(item -> migrationObjectKey(item.getTenantId(), item.getOrgId(), item.getObjectId()))
                .collect(Collectors.toSet());
        List<SysWarehousePositionBarcode> insertBatch = new ArrayList<>();
        for (SysWarehousePositionBarcode object : validObjects) {
            // 已有任意状态条码记录的对象直接跳过：重复执行不重复生成、不改动既有条码
            if (existingObjectKeys.contains(migrationObjectKey(
                    object.getTenantId(), object.getOrgId(), object.getObjectId()))) {
                continue;
            }
            SysWarehousePositionBarcode barcode = new SysWarehousePositionBarcode();
            // insertBatchSomeColumn 批量插入不走单条插入的主键自动填充，必须预生成雪花主键
            barcode.setId(IdWorker.getId());
            barcode.setTenantId(object.getTenantId());
            barcode.setOrgId(object.getOrgId());
            barcode.setObjectType(object.getObjectType());
            barcode.setObjectId(object.getObjectId());
            barcode.setBarcode(object.getBarcode());
            barcode.setObjectCode(object.getObjectCode());
            barcode.setGenerateMode(generateMode);
            barcode.setStatus(object.getStatus());
            barcode.setVersion(0L);
            insertBatch.add(barcode);
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            try {
                baseMapper.insertBatchSomeColumn(insertBatch);
            } catch (DuplicateKeyException e) {
                // 并发补齐或历史数据占用条码值时，唯一索引兜底转为业务错误
                throw new ServiceException(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_DUPLICATE);
            }
        }
        return insertBatch.size();
    }

    private String migrationObjectKey(Long tenantId, Long orgId, Long objectId) {
        return tenantId + ":" + orgId + ":" + objectId;
    }

    /**
     * 加载待处理对象并校验存在性与当前组织归属。
     *
     * @param objectType 对象类型
     * @param objectIds  指定对象 ID；为空表示当前组织全部对象
     * @param user       当前用户
     * @return 对象列表
     */
    private List<SysWarehousePositionBarcode> loadObjects(Integer objectType, List<Long> objectIds,
                                                          SimpleUserInfo user) {
        if (CollUtil.isNotEmpty(objectIds) && objectIds.stream().distinct().count() != objectIds.size()) {
            // 指定对象 ID 不得重复
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.equals(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), objectType)) {
            List<SysWarehouse> warehouses;
            if (CollUtil.isEmpty(objectIds)) {
                warehouses = sysWarehouseService.list(new LambdaQueryWrapper<SysWarehouse>()
                        .eq(SysWarehouse::getOrgId, user.getOrgId())
                        .eq(SysWarehouse::getDeleteFlag, 0));
            } else {
                warehouses = sysWarehouseService.listByIds(objectIds).stream()
                        .filter(Objects::nonNull)
                        .filter(item -> Objects.equals(item.getOrgId(), user.getOrgId()))
                        .collect(Collectors.toList());
                // 指定对象存在性校验：缺失或跨组织整批失败
                if (warehouses.size() != objectIds.stream().distinct().count()) {
                    throw new ServiceException(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_OBJECT_NOT_FOUND);
                }
            }
            return warehouses.stream()
                    .map(item -> buildBarcodeObject(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(),
                            item.getWarehouseId(), item.getWarehouseCode(), item.getPositionManagement(),
                            item.getWarehouseStatus(), null))
                    .collect(Collectors.toList());
        }
        // 仓位对象通过仓库归属当前组织
        List<SysWarehouse> orgWarehouses = sysWarehouseService.list(new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, user.getOrgId())
                .eq(SysWarehouse::getDeleteFlag, 0));
        Set<Long> orgWarehouseIds = orgWarehouses.stream().map(SysWarehouse::getWarehouseId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(objectIds) && CollUtil.isEmpty(orgWarehouseIds)) {
            // 当前组织无仓库时不存在可补齐的仓位
            return List.of();
        }
        List<SysWarehousePosition> positions;
        if (CollUtil.isEmpty(objectIds)) {
            positions = sysWarehousePositionService.list(new LambdaQueryWrapper<SysWarehousePosition>()
                    .in(SysWarehousePosition::getWarehouseId, orgWarehouseIds));
        } else {
            positions = sysWarehousePositionService.listByIds(objectIds).stream()
                    .filter(Objects::nonNull)
                    .filter(item -> orgWarehouseIds.contains(item.getWarehouseId()))
                    .collect(Collectors.toList());
            // 指定对象存在性校验：缺失或跨组织整批失败
            if (positions.size() != objectIds.stream().distinct().count()) {
                throw new ServiceException(AdminErrorCode.WAREHOUSE_POSITION_BARCODE_OBJECT_NOT_FOUND);
            }
        }
        // 仓位条码需携带仓库编码，批量取所属仓库编码
        Map<Long, String> warehouseCodeMap = loadWarehouseCodeMap(positions.stream()
                .map(SysWarehousePosition::getWarehouseId).distinct().toList());
        return positions.stream()
                .map(item -> buildBarcodeObject(WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(),
                        item.getId(), item.getPositionCode(), null, item.getStatus(),
                        warehouseCodeMap.get(item.getWarehouseId())))
                .collect(Collectors.toList());
    }

    /**
     * 组装补齐用的仓位条码对象（全租户口径）：状态取仓位当前启停状态，
     * 仓位管理禁用的仓库下仓位条码一律按停用补齐。
     * <p>仓位表无组织字段，条码的租户与组织归属取所属仓库；
     * 仓库自身禁用不影响仓位条码状态，与禁用仓库只停用仓库自身条码的口径一致。</p>
     *
     * @param warehouses 全部租户且租户/组织归属齐全的仓库，包含逻辑删除记录
     * @return 仓位条码对象集合
     */
    private List<SysWarehousePositionBarcode> buildBackfillPositionObjects(List<SysWarehouse> warehouses) {
        if (CollUtil.isEmpty(warehouses)) {
            return List.of();
        }
        // 仓位条码需携带仓库编码，仓位管理状态与租户/组织归属均取所属仓库当前值
        Map<Long, SysWarehouse> warehouseMap = warehouses.stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, item -> item, (a, b) -> a));
        List<SysWarehousePosition> positions = sysWarehousePositionService.list(
                new LambdaQueryWrapper<SysWarehousePosition>()
                        .in(SysWarehousePosition::getWarehouseId, warehouseMap.keySet()));
        return positions.stream()
                .map(item -> {
                    SysWarehouse warehouse = warehouseMap.get(item.getWarehouseId());
                    // 仓位管理禁用的仓库不使用仓位，其下仓位条码一律按停用补齐
                    Integer status = !Objects.equals(warehouse.getDeleteFlag(), 1)
                            && Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement())
                            ? item.getStatus() : EnableDisableEnum.DISABLE.getValue();
                    SysWarehousePositionBarcode object = buildBarcodeObject(
                            WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(),
                            item.getId(), item.getPositionCode(), null, status, warehouse.getWarehouseCode());
                    object.setTenantId(warehouse.getTenantId());
                    object.setOrgId(warehouse.getOrgId());
                    return object;
                })
                .collect(Collectors.toList());
    }

    /**
     * 组装对象期望的条码及状态，用于统一批量创建和状态同步。
     *
     * @param objectType         对象类型
     * @param objectId           对象 ID
     * @param objectCode         对象业务编码
     * @param positionManagement 仓库是否启用仓位管理，仓位传 null
     * @param status             对象启停状态
     * @param warehouseCode      所属仓库编码，仓位传所属仓库编码，仓库传 null
     * @return 期望条码状态
     */
    private SysWarehousePositionBarcode buildBarcodeObject(Integer objectType, Long objectId, String objectCode,
                                                            Integer positionManagement, Integer status,
                                                            String warehouseCode) {
        SysWarehousePositionBarcode barcode = new SysWarehousePositionBarcode();
        barcode.setObjectType(objectType);
        barcode.setObjectId(objectId);
        barcode.setObjectCode(objectCode);
        barcode.setBarcode(buildPositionBarcode(objectType, objectCode, positionManagement, warehouseCode));
        barcode.setStatus(status);
        return barcode;
    }

    /**
     * 生成位置条码：对象类型前缀 + 业务编码；仓库前缀按是否启用仓位管理区分。
     * <p>仓位条码 = POS + 仓库编码 + 仓位编码，跨仓库不重复，扫码可唯一定位到物理位置；
     * 仓库条码 = WH/WN + 仓库编码。</p>
     *
     * @param objectType         对象类型
     * @param objectCode         业务编码
     * @param positionManagement 仓库是否启用仓位管理：0 启用 1 禁用（仓位传 null）
     * @param warehouseCode      所属仓库编码，仓位传所属仓库编码，仓库传 null
     * @return 位置条码
     */
    private String buildPositionBarcode(Integer objectType, String objectCode, Integer positionManagement,
                                        String warehouseCode) {
        String prefix;
        if (Objects.equals(WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), objectType)) {
            prefix = Objects.equals(EnableDisableEnum.ENABLE.getValue(), positionManagement)
                    ? BARCODE_PREFIX_WAREHOUSE : BARCODE_PREFIX_WAREHOUSE_NO_POSITION;
            return prefix + objectCode;
        }
        prefix = BARCODE_PREFIX_POSITION;
        return prefix + warehouseCode + objectCode;
    }

    /**
     * 批量查询仓库编码映射（warehouseId -> warehouseCode）。
     *
     * @param warehouseIds 仓库 ID 集合
     * @return 仓库编码映射，仓库不存在时为 null
     */
    private Map<Long, String> loadWarehouseCodeMap(List<Long> warehouseIds) {
        if (CollUtil.isEmpty(warehouseIds)) {
            return Map.of();
        }
        return sysWarehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, SysWarehouse::getWarehouseCode, (a, b) -> a));
    }

}
