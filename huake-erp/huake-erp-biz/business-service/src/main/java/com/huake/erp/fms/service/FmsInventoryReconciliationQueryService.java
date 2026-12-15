package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInventoryReconciliationResultMapper;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsListVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.user.util.ExcelUtil;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存对账 READY 结果分页、合计和导出服务。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Service
@RequiredArgsConstructor
public class FmsInventoryReconciliationQueryService {

    private static final int EXPORT_BATCH_SIZE = 1000;
    private static final long EXPORT_LIMIT = 1_000_000L;
    private final FmsInventoryReconciliationBuildService buildService;
    private final FmsInventoryReconciliationResultMapper resultMapper;
    private final SysWarehouseI18nConvertService warehouseI18nConvertService;

    /**
     * 数据库分页查询 READY 库存对账结果。
     *
     * @param request 查询条件
     * @return 全局金额排序后的结果页
     */
    public BaseResult<Page<FmsInvReconciliationStatisticsListVo>> page(
            FmsInventoryReconciliationReqVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInventoryReconciliationBuild build = validateRequest(request);
        validateBuildDate(request, build);
        Page<FmsInvReconciliationStatisticsListVo> page = new Page<>(request.getPageNum(), request.getPageSize());
        Page<FmsInvReconciliationStatisticsListVo> result = resultMapper.selectResultPage(
                page, request, user.getTenantId(), user.getOrgId());
        long rowIndex = (result.getCurrent() - 1) * result.getSize() + 1;
        for (FmsInvReconciliationStatisticsListVo row : result.getRecords()) {
            row.setRowIndex(Math.toIntExact(rowIndex++));
        }
        warehouseI18nConvertService.convertWarehouseI18nName(result.getRecords(),
                FmsInvReconciliationStatisticsListVo::getWarehouseId,
                FmsInvReconciliationStatisticsListVo::setWarehouseName);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 使用与分页完全相同的过滤 SQL 汇总库存对账顶部数据。
     *
     * @param request 查询条件
     * @return 顶部合计
     */
    public BaseResult<FmsInvReconciliationStatisticsRespVo> summary(
            FmsInventoryReconciliationReqVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInventoryReconciliationBuild build = validateRequest(request);
        validateBuildDate(request, build);
        return BaseResult.ofSuccess(resultMapper.selectSummary(
                request, user.getTenantId(), user.getOrgId()));
    }

    /**
     * 按数据库批次流式导出同一 READY build。
     *
     * @param request  查询条件
     * @param response HTTP 响应
     * @return 导出结果
     */
    @SneakyThrows
    public BaseResult<Object> export(FmsInventoryReconciliationReqVo request,
                                     HttpServletResponse response) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInventoryReconciliationBuild build = validateRequest(request);
        validateBuildDate(request, build);
        long count = resultMapper.countResult(request, user.getTenantId(), user.getOrgId());
        if (count == 0) {
            return BaseResult.ofFail(CommonErrorCode.THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY);
        }
        if (count > EXPORT_LIMIT) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_EXPORT_LIMIT_EXCEEDED);
        }
        renewExportLease(build.getId());

        ExcelUtil.setMetaData(response);
        WriteCellStyle contentStyle = new WriteCellStyle();
        contentStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        HorizontalCellStyleStrategy style = new HorizontalCellStyleStrategy(new WriteCellStyle(), contentStyle);
        ClassPathResource template = new ClassPathResource("templates/invReconciliationStatisticsExportExcel.xlsx");
        ExcelWriter writer = EasyExcelFactory.write(response.getOutputStream())
                .registerWriteHandler(style).withTemplate(template.getInputStream())
                .excelType(ExcelTypeEnum.XLSX).build();
        WriteSheet sheet = EasyExcelFactory.writerSheet(0).build();
        try {
            for (long offset = 0; offset < count; offset += EXPORT_BATCH_SIZE) {
                renewExportLease(build.getId());
                List<FmsInvReconciliationStatisticsListVo> rows = resultMapper.selectExportBatch(
                        request, user.getTenantId(), user.getOrgId(), offset, EXPORT_BATCH_SIZE);
                if (CollUtil.isEmpty(rows)) {
                    break;
                }
                warehouseI18nConvertService.convertWarehouseI18nName(rows,
                        FmsInvReconciliationStatisticsListVo::getWarehouseId,
                        FmsInvReconciliationStatisticsListVo::setWarehouseName);
                for (int index = 0; index < rows.size(); index++) {
                    rows.get(index).setRowIndex(Math.toIntExact(offset + index + 1));
                }
                writer.write(rows, sheet);
            }
        } finally {
            ExcelUtil.close(writer, response);
        }
        return BaseResult.ofSuccess(CommonErrorCode.EXPORTED_SUCCESSFULLY);
    }

    private FmsInventoryReconciliationBuild validateRequest(FmsInventoryReconciliationReqVo request) {
        if (request == null || request.getBuildId() == null) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_ID_REQUIRED);
        }
        return buildService.requireReady(request.getBuildId());
    }

    private void renewExportLease(Long buildId) {
        if (buildService.extendExportLease(buildId, LocalDateTime.now().plusMinutes(30)) != 1) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_NOT_READY);
        }
    }

    private void validateBuildDate(FmsInventoryReconciliationReqVo request,
                                   FmsInventoryReconciliationBuild build) {
        LocalDate start = build.getStartTime().toLocalDate();
        LocalDate end = build.getEndTimeExclusive().minusDays(1).toLocalDate();
        if (request.getStartTime() != null && !request.getStartTime().equals(start)
                || request.getEndTime() != null && !request.getEndTime().equals(end)) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_DATE_MISMATCH);
        }
    }
}
