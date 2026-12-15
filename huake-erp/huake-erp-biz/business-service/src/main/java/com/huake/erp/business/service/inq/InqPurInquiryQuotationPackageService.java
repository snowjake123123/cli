package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqPurInquiryProductQuotationMapper;
import com.huake.erp.business.dao.inq.InqPurInquiryProductSpuRecommendMapper;
import com.huake.erp.business.dao.inq.InqPurInquiryQuotationPackageMapper;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductSpuMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationPackage;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPackageSaveReqVo;
import com.huake.erp.business.vo.resp.inq.InqPdPackageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购询价单产品报价信息包装信息表(InqPurInquiryQuotationPackage)表服务接口
 * <p>
 * 包装信息统一以产品档案 pd_package(PdPackage, pd_id=skuPdId, related_type=1) 为准：
 * 读取直接返回档案记录（按sort升序）；保存按“ID保留式合并”覆盖写档案并记录差异日志。
 * 报价单本地表 biz_inq_pur_inquiry_quotation_package 不再读取、不再新增写入（仅保留级联删除/同步等历史能力，待删表）。
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Slf4j
@Service
public class InqPurInquiryQuotationPackageService extends ServiceImpl<InqPurInquiryQuotationPackageMapper, InqPurInquiryQuotationPackage> {

    /**
     * SKU关联类型
     */
    private static final int RELATED_TYPE_SKU = 1;

    private static final String ACTION_TITLE_EDIT_PACKAGE = "action.InqPurInquiryProductQuotation.editPackage";

    @Resource
    private InqPurInquiryProductQuotationMapper inqPurInquiryProductQuotationMapper;
    @Resource
    private InqSaleInquiryProductSpuMapper inqSaleInquiryProductSpuMapper;
    @Resource
    private InqPurInquiryProductSpuRecommendMapper inqPurInquiryProductSpuRecommendMapper;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    // ==================== 产品档案包装信息读取 ====================

    /**
     * 按skuPdId读取产品档案包装信息（pd_package, related_type=1，按sort升序）
     *
     * @param skuPdId sku产品id
     * @return 档案包装列表，无则空列表
     */
    public List<PdPackage> listPackageBySkuPdId(Long skuPdId) {
        if (Objects.isNull(skuPdId)) {
            return new ArrayList<>();
        }
        List<PdPackage> list = pdPackageService.getPackageByPdIds(List.of(skuPdId), RELATED_TYPE_SKU);
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        return list.stream()
                .sorted(Comparator.comparing((PdPackage p) -> p.getSort() == null ? Integer.MAX_VALUE : p.getSort())
                        .thenComparing(p -> p.getPackageId() == null ? 0L : p.getPackageId()))
                .collect(Collectors.toList());
    }


    /**
     * 销售询价单获取包裹信息
     *
     * @param quotationId 报价单ID
     * @param skuPdId     sku产品ID
     * @return 档案包装列表，无则空列表
     */
    public List<InqPdPackageRespVo> listPackageByQuotationIdSkuPdId(Long quotationId, Long skuPdId) {
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationMapper.selectById(quotationId);
        if (Objects.isNull(quotation)) {
            return new ArrayList<>();
        }
        List<PdPackage> list = listPackageBySkuPdId(skuPdId);
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        Long printPackageId = quotation.getPrintPackageId();
        List<InqPdPackageRespVo> result = new ArrayList<>();
        boolean hasMatched = false;
        for (PdPackage pkg : list) {
            InqPdPackageRespVo vo = new InqPdPackageRespVo();
            BeanUtils.copyProperties(pkg, vo);
            boolean selected = printPackageId != null && printPackageId.equals(pkg.getPackageId());
            if (selected) {
                hasMatched = true;
            }
            vo.setSelect(selected);
            result.add(vo);
        }
        if (!hasMatched) {
            result.get(0).setSelect(true);
        }
        return result;
    }

    /**
     * 按skuPdId集合批量读取产品档案包装信息
     *
     * @param skuPdIds sku产品id集合
     * @return key=skuPdId
     */
    public Map<Long, List<PdPackage>> listPackageMapBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return new HashMap<>();
        }
        Map<Long, List<PdPackage>> map = pdPackageService.getPackageMapBySkuPdIds(skuPdIds);
        map.replaceAll((k, v) -> v.stream()
                .sorted(Comparator.comparing((PdPackage p) -> p.getSort() == null ? Integer.MAX_VALUE : p.getSort())
                        .thenComparing(p -> p.getPackageId() == null ? 0L : p.getPackageId()))
                .collect(Collectors.toList()));
        return map;
    }

    /**
     * 按skuPdId集合统计产品档案包装信息数量
     *
     * @param skuPdIds sku产品id集合
     * @return key=skuPdId, value=包装行数
     */
    public Map<Long, Long> countPackageMapBySkuPdIds(List<Long> skuPdIds) {
        Map<Long, List<PdPackage>> map = listPackageMapBySkuPdIds(skuPdIds);
        if (CollUtil.isEmpty(map)) {
            return new HashMap<>();
        }
        Map<Long, Long> result = new HashMap<>();
        map.forEach((skuPdId, list) -> result.put(skuPdId, (long) (list == null ? 0 : list.size())));
        return result;
    }

    /**
     * 获取产品档案包装信息（接口：采购询价单-查询报价信息的包装信息）
     *
     * @param skuPdId sku产品id（原报价信息ID语义已变更）
     * @return 档案包装列表
     */
    public BaseResult<List<PdPackage>> getPackage(Long skuPdId) {
        if (Objects.isNull(skuPdId)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(listPackageBySkuPdId(skuPdId));
    }

    // ==================== 产品档案包装保存（ID保留式合并+差异日志） ====================

    /**
     * 保存或更新包装信息：覆盖写产品档案 pd_package（related_type=1）
     *
     * @param reqVo 保存请求参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveOrUpdatePackage(InqPurInquiryPackageSaveReqVo reqVo) {
        Long quotationId = reqVo.getQuotationId();
        // 查询报价信息
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationMapper.selectById(quotationId);
        if (Objects.isNull(quotation)) {
            return BaseResult.ofFail(InqErrorCode.E92001);
        }
        // 校验是否关联供货商
        if (Objects.isNull(quotation.getSkuPdId())) {
            return BaseResult.ofFail(InqErrorCode.E92002);
        }
        mergePackageToPdArchive(quotation, reqVo.getPackageList());
        return BaseResult.ofSuccess();
    }

    /**
     * 将报价行的包装信息合并写入产品档案 pd_package。
     * 规则：
     * 1. 带id且档案存在→整行内容相同则不写（沿用id）；有差异则“删旧行+插新行”整体替换并记录字段差异日志（a→b）；
     * 2. 不带id→按业务字段全等匹配档案旧行（命中沿用旧id不写）；无匹配→新增；
     * 3. 提交中不存在的旧行→删除；
     * 4. 被删除/替换行若被报价行 printPackageId 引用，则同步置空（打印时回退取第一条）；
     * 5. 无任何增删改时，不落库不记录日志；sort 随提交顺序重排，单独变化不记日志。
     *
     * @param quotation     报价行（须含skuPdId、所属采购询价单id，用于日志）
     * @param submittedList 提交的包装信息列表（产品档案pd_package结构）
     */
    @Transactional(rollbackFor = Exception.class)
    public void mergePackageToPdArchive(InqPurInquiryProductQuotation quotation, List<PdPackage> submittedList) {
        Long skuPdId = quotation.getSkuPdId();
        if (Objects.isNull(skuPdId)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<PdPackage> oldRows = listPackageBySkuPdId(skuPdId);
        List<PdPackage> newRows = normalizeSubmitted(submittedList, skuPdId);
        if (CollUtil.isEmpty(newRows)) {
            newRows = new ArrayList<>();
        }

        Map<Long, PdPackage> oldById = oldRows.stream()
                .filter(r -> Objects.nonNull(r.getPackageId()))
                .collect(Collectors.toMap(PdPackage::getPackageId, r -> r, (a, b) -> a));
        List<PdPackage> restOldRows = new ArrayList<>(oldRows);

        List<PdPackage> insertRows = new ArrayList<>();   // 新增/变更后待插入的行（无id）
        List<Long> deleteIds = new ArrayList<>();          // 需删除的旧行
        Map<PdPackage, List<FieldDiff>> updateDiffMap = new LinkedHashMap<>();
        List<PdPackage> deleteRows = new ArrayList<>();
        Set<Long> matchedOldIds = new java.util.HashSet<>();
        // sort 单独变化的行（仅更新sort，不记日志）
        List<PdPackage> sortOnlyRows = new ArrayList<>();

        int sortIndex = 0;
        for (PdPackage row : newRows) {
            PdPackage old = null;
            if (Objects.nonNull(row.getPackageId())) {
                old = oldById.get(row.getPackageId());
            }
            if (Objects.isNull(old)) {
                // 未按id匹配，尝试业务字段全等匹配剩余旧行
                old = matchByContent(restOldRows, row);
            }
            if (Objects.nonNull(old)) {
                matchedOldIds.add(old.getPackageId());
                restOldRows.remove(old);
                row.setPackageId(old.getPackageId());
                List<FieldDiff> diffs = diffPackageRow(old, row);
                if (CollUtil.isNotEmpty(diffs)) {
                    updateDiffMap.put(row, diffs);
                    deleteIds.add(old.getPackageId());
                    row.setPackageId(null);
                    insertRows.add(row);
                } else if (!Objects.equals(old.getSort(), row.getSort())) {
                    // 仅顺序变化：只更新sort
                    PdPackage sortOnly = new PdPackage();
                    sortOnly.setPackageId(old.getPackageId());
                    sortOnly.setSort(row.getSort());
                    sortOnly.setUpdateBy(user.getUserId());
                    sortOnly.setUpdateTime(new Date());
                    sortOnlyRows.add(sortOnly);
                }
            } else {
                row.setPackageId(null);
                insertRows.add(row);
            }
            sortIndex++;
        }
        oldRows.forEach(old -> {
            if (!matchedOldIds.contains(old.getPackageId())) {
                deleteIds.add(old.getPackageId());
                deleteRows.add(old);
            }
        });

        boolean hasChange = CollUtil.isNotEmpty(insertRows) || CollUtil.isNotEmpty(deleteIds) || CollUtil.isNotEmpty(sortOnlyRows);
        if (!hasChange) {
            return;
        }
        // 1. 删除被替换/被移除的旧行，并清理报价行对已删除包装id的打印引用
        if (CollUtil.isNotEmpty(deleteIds)) {
            pdPackageService.getBaseMapper().deleteBatchIds(deleteIds);
            clearPrintPackageRef(deleteIds);
        }
        // 2. 仅顺序变化：更新sort
        if (CollUtil.isNotEmpty(sortOnlyRows)) {
            sortOnlyRows.forEach(p -> pdPackageService.getBaseMapper().updateById(p));
        }
        // 3. 新增（变更行与新增行统一按提交内容插入）
        if (CollUtil.isNotEmpty(insertRows)) {
            for (PdPackage pack : insertRows) {
                pack.setPackageId(IdWorker.getId());
                pack.setPdId(skuPdId);
                pack.setRelatedType(RELATED_TYPE_SKU);
                pack.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                pack.setCreateBy(user.getUserId());
                pack.setTenantId(user.getTenantId());
                pack.setCreateTime(new Date());
            }
            pdPackageService.saveBatch(insertRows);
        }
        // 4. 记录差异日志（变更行按字段记录a→b；纯新增/纯删除行单独记录，被替换的旧行不计入新增/删除日志）
        List<PdPackage> pureInsertRows = insertRows.stream()
                .filter(r -> !updateDiffMap.containsKey(r))
                .toList();
        recordChangeLogs(quotation, user, updateDiffMap, pureInsertRows, deleteRows);
    }

    /**
     * 报价行 printPackageId 引用的包装被删除/替换时，将其置空（打印时回退取第一条）
     */
    private void clearPrintPackageRef(List<Long> packageIds) {
        if (CollUtil.isEmpty(packageIds)) {
            return;
        }
        inqPurInquiryProductQuotationMapper.update(null, new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getPrintPackageId, packageIds)
                .set(InqPurInquiryProductQuotation::getPrintPackageId, null));
    }

    // ==================== 包装字段比较与日志 ====================

    private static class FieldDiff {
        private final String fieldKey;
        private final String fieldLabel;
        private final String oldValue;
        private final String newValue;

        FieldDiff(String fieldKey, String fieldLabel, String oldValue, String newValue) {
            this.fieldKey = fieldKey;
            this.fieldLabel = fieldLabel;
            this.oldValue = oldValue;
            this.newValue = newValue;
        }
    }

    /**
     * 按业务字段全等匹配剩余旧行（不带id的提交行可命中内容相同的旧行，沿用其id）
     */
    private PdPackage matchByContent(List<PdPackage> restOldRows, PdPackage row) {
        for (PdPackage old : restOldRows) {
            if (samePackageContent(old, row)) {
                return old;
            }
        }
        return null;
    }

    private boolean samePackageContent(PdPackage a, PdPackage b) {
        return Objects.equals(trimToNull(a.getPackageModes()), trimToNull(b.getPackageModes()))
                && Objects.equals(trimToNull(a.getPackageEnModes()), trimToNull(b.getPackageEnModes()))
                && equalsDecimal(a.getNetWeight(), b.getNetWeight())
                && Objects.equals(trimToNull(a.getNetWeightUnit()), trimToNull(b.getNetWeightUnit()))
                && equalsDecimal(a.getGrossWeight(), b.getGrossWeight())
                && Objects.equals(trimToNull(a.getGrossWeightUnit()), trimToNull(b.getGrossWeightUnit()))
                && equalsDecimal(a.getPackageNetWeight(), b.getPackageNetWeight())
                && Objects.equals(trimToNull(a.getPackageNetWeightUnit()), trimToNull(b.getPackageNetWeightUnit()))
                && equalsDecimal(a.getPackageGrossWeight(), b.getPackageGrossWeight())
                && Objects.equals(trimToNull(a.getPackageGrossWeightUnit()), trimToNull(b.getPackageGrossWeightUnit()))
                && equalsDecimal(a.getPackageCount(), b.getPackageCount())
                && Objects.equals(trimToNull(a.getMeterUnitName()), trimToNull(b.getMeterUnitName()))
                && Objects.equals(trimToNull(a.getPackageUnit()), trimToNull(b.getPackageUnit()))
                && equalsDecimal(a.getLength(), b.getLength())
                && equalsDecimal(a.getWidth(), b.getWidth())
                && equalsDecimal(a.getHeight(), b.getHeight())
                && equalsDecimal(a.getVolume(), b.getVolume())
                && Objects.equals(trimToNull(a.getLengthUnitName()), trimToNull(b.getLengthUnitName()))
                && Objects.equals(trimToNull(a.getVolumeUnitName()), trimToNull(b.getVolumeUnitName()))
                && Objects.equals(trimToNull(a.getRemarks()), trimToNull(b.getRemarks()));
    }

    private List<FieldDiff> diffPackageRow(PdPackage oldRow, PdPackage newRow) {
        List<FieldDiff> diffs = new ArrayList<>();
        diffField(diffs, "packageModes", "包装方式", oldRow.getPackageModes(), newRow.getPackageModes());
        diffField(diffs, "packageEnModes", "包装方式英文", oldRow.getPackageEnModes(), newRow.getPackageEnModes());
        diffBigDecimal(diffs, "netWeight", "净重", oldRow.getNetWeight(), newRow.getNetWeight());
        diffField(diffs, "netWeightUnit", "净重单位", oldRow.getNetWeightUnit(), newRow.getNetWeightUnit());
        diffBigDecimal(diffs, "grossWeight", "毛重", oldRow.getGrossWeight(), newRow.getGrossWeight());
        diffField(diffs, "grossWeightUnit", "毛重单位", oldRow.getGrossWeightUnit(), newRow.getGrossWeightUnit());
        diffBigDecimal(diffs, "packageNetWeight", "包装净重", oldRow.getPackageNetWeight(), newRow.getPackageNetWeight());
        diffField(diffs, "packageNetWeightUnit", "包装净重单位", oldRow.getPackageNetWeightUnit(), newRow.getPackageNetWeightUnit());
        diffBigDecimal(diffs, "packageGrossWeight", "包装毛重", oldRow.getPackageGrossWeight(), newRow.getPackageGrossWeight());
        diffField(diffs, "packageGrossWeightUnit", "包装毛重单位", oldRow.getPackageGrossWeightUnit(), newRow.getPackageGrossWeightUnit());
        diffBigDecimal(diffs, "packageCount", "包装数量", oldRow.getPackageCount(), newRow.getPackageCount());
        diffField(diffs, "meterUnitName", "计量单位", oldRow.getMeterUnitName(), newRow.getMeterUnitName());
        diffField(diffs, "packageUnit", "包装单位", oldRow.getPackageUnit(), newRow.getPackageUnit());
        diffBigDecimal(diffs, "length", "长", oldRow.getLength(), newRow.getLength());
        diffBigDecimal(diffs, "width", "宽", oldRow.getWidth(), newRow.getWidth());
        diffBigDecimal(diffs, "height", "高", oldRow.getHeight(), newRow.getHeight());
        diffBigDecimal(diffs, "volume", "体积", oldRow.getVolume(), newRow.getVolume());
        diffField(diffs, "lengthUnitName", "长度单位", oldRow.getLengthUnitName(), newRow.getLengthUnitName());
        diffField(diffs, "volumeUnitName", "体积单位", oldRow.getVolumeUnitName(), newRow.getVolumeUnitName());
        diffField(diffs, "remarks", "备注", oldRow.getRemarks(), newRow.getRemarks());
        return diffs;
    }

    private void diffField(List<FieldDiff> diffs, String key, String label, String oldValue, String newValue) {
        if (!Objects.equals(trimToNull(oldValue), trimToNull(newValue))) {
            diffs.add(new FieldDiff(key, label, trimToNull(oldValue), trimToNull(newValue)));
        }
    }

    private void diffBigDecimal(List<FieldDiff> diffs, String key, String label, BigDecimal oldValue, BigDecimal newValue) {
        boolean same = oldValue == null ? newValue == null : (newValue != null && oldValue.compareTo(newValue) == 0);
        if (!same) {
            diffs.add(new FieldDiff(key, label, oldValue == null ? null : oldValue.toPlainString(),
                    newValue == null ? null : newValue.toPlainString()));
        }
    }

    private boolean equalsDecimal(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : (b != null && a.compareTo(b) == 0);
    }

    private void recordChangeLogs(InqPurInquiryProductQuotation quotation, SimpleUserInfo user,
                                  Map<PdPackage, List<FieldDiff>> updateDiffMap,
                                  List<PdPackage> insertRows, List<PdPackage> deleteRows) {
        try {
            Long inquiryId = quotation.getInquiryId();
            String detailIdentifier = resolveProductName(quotation);
            String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();
            List<SysFieldChangeLog> logs = new ArrayList<>();
            updateDiffMap.forEach((row, diffs) -> {
                String rowDesc = packageRowDesc(row);
                for (FieldDiff diff : diffs) {
                    logs.add(buildLog(inquiryId, detailIdentifier, batchId, FieldChangeActionType.UPDATE.getCode(),
                            diff.fieldKey, diff.fieldLabel + "(" + rowDesc + ")", diff.oldValue, diff.newValue));
                }
            });
            for (PdPackage row : insertRows) {
                logs.add(buildLog(inquiryId, detailIdentifier, batchId, FieldChangeActionType.CREATE.getCode(),
                        "package", "新增包装", "", packageRowDesc(row)));
            }
            for (PdPackage row : deleteRows) {
                logs.add(buildLog(inquiryId, detailIdentifier, batchId, FieldChangeActionType.DELETE.getCode(),
                        "package", "删除包装", packageRowDesc(row), ""));
            }
            logs.forEach(v -> fieldChangeLogService.recordOperationLog(user, v));
        } catch (Exception e) {
            log.error("记录包装档案变更日志失败: quotationId={}", quotation.getId(), e);
        }
    }

    private SysFieldChangeLog buildLog(Long inquiryId, String detailIdentifier, String batchId, String actionType,
                                       String fieldKey, String fieldLabel, String oldValue, String newValue) {
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setBatchId(batchId);
        changeLog.setActionType(actionType);
        changeLog.setActionTitle(ACTION_TITLE_EDIT_PACKAGE);
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setEntityId(inquiryId);
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setFieldKey(fieldKey);
        changeLog.setFieldLabel(fieldLabel);
        changeLog.setFieldType(FieldType.STRING.name());
        changeLog.setOldValue(oldValue);
        changeLog.setNewValue(newValue);
        return changeLog;
    }

    private String packageRowDesc(PdPackage row) {
        if (row == null) {
            return "";
        }
        String modes = trimToNull(row.getPackageModes());
        String enModes = trimToNull(row.getPackageEnModes());
        String desc = modes == null ? "" : modes;
        if (enModes != null) {
            desc = desc.isEmpty() ? enModes : desc + "/" + enModes;
        }
        return CharSequenceUtil.isBlank(desc) ? "包装" : desc;
    }

    /**
     * 归一化提交的包装行：空id归零、补齐pdId/relatedType、重排sort
     */
    private List<PdPackage> normalizeSubmitted(List<PdPackage> submittedList, Long skuPdId) {
        List<PdPackage> result = new ArrayList<>();
        if (CollUtil.isEmpty(submittedList)) {
            return result;
        }
        int sort = 0;
        for (PdPackage row : submittedList) {
            if (row == null) {
                continue;
            }
            if (row.getPackageId() != null && row.getPackageId() == 0L) {
                row.setPackageId(null);
            }
            row.setPdId(skuPdId);
            row.setRelatedType(RELATED_TYPE_SKU);
            row.setSort(sort++);
            result.add(row);
        }
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String resolveProductName(InqPurInquiryProductQuotation quotation) {
        try {
            if (Objects.equals(quotation.getSpuPdType(), 1)) {
                InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendMapper.selectById(quotation.getPdInfoId());
                if (recommend != null && CharSequenceUtil.isNotBlank(recommend.getCodeName())) {
                    return recommend.getCodeName();
                }
            } else {
                InqSaleInquiryProductSpu spu = inqSaleInquiryProductSpuMapper.selectById(quotation.getPdInfoId());
                if (spu != null && CharSequenceUtil.isNotBlank(spu.getCodeName())) {
                    return spu.getCodeName();
                }
            }
        } catch (Exception e) {
            log.warn("解析报价行产品名称失败: quotationId={}", quotation.getId(), e);
        }
        return CharSequenceUtil.isBlank(quotation.getSupplierName()) ? "报价产品" : quotation.getSupplierName();
    }

    // ==================== 历史能力（报价单本地表，等待删表） ====================

    /**
     * 批量根据报价信息ID查询本地包装信息（历史数据保留用）
     */
    public List<InqPurInquiryQuotationPackage> queryPackagesByQuotationIds(List<Long> quotationIds) {
        if (CollUtil.isEmpty(quotationIds)) {
            return new ArrayList<>();
        }
        return list(new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                .in(InqPurInquiryQuotationPackage::getQuotationPdId, quotationIds)
                .orderByAsc(InqPurInquiryQuotationPackage::getSort));
    }

    /**
     * 同步包装信息到产品档案
     * 在采购询价单状态变为"已完成"时调用（历史报价单本地包装回填档案）
     *
     * @param purInquiryIds 采购询价单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncPackageToPdArchive(Set<Long> purInquiryIds) {
        if (CollUtil.isEmpty(purInquiryIds)) {
            return;
        }

        // 查询需要同步的报价信息
        List<InqPurInquiryProductQuotation> quotationList = inqPurInquiryProductQuotationMapper.selectList(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getInquiryId, purInquiryIds)
                        .eq(InqPurInquiryProductQuotation::getIsQuoted, 1)
                        .isNotNull(InqPurInquiryProductQuotation::getSkuPdId));

        if (CollUtil.isEmpty(quotationList)) {
            return;
        }

        // 获取所有报价信息ID
        List<Long> quotationPdIds = quotationList.stream()
                .map(InqPurInquiryProductQuotation::getId)
                .toList();

        // 查询本地包装信息
        List<InqPurInquiryQuotationPackage> allPackageList = list(new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                .in(InqPurInquiryQuotationPackage::getQuotationPdId, quotationPdIds));

        // 按报价信息ID分组
        Map<Long, List<InqPurInquiryQuotationPackage>> packageMap = allPackageList.stream()
                .collect(Collectors.groupingBy(InqPurInquiryQuotationPackage::getQuotationPdId));

        // 遍历每个报价信息，同步到产品档案
        for (InqPurInquiryProductQuotation quotation : quotationList) {
            List<InqPurInquiryQuotationPackage> packageList = packageMap.get(quotation.getId());
            if (CollUtil.isEmpty(packageList)) {
                continue;
            }

            // 转换为产品档案包装信息格式
            List<PdPackage> pdPackages = new ArrayList<>();
            for (InqPurInquiryQuotationPackage pkg : packageList) {
                PdPackage pdPackage = new PdPackage();
                pdPackage.setPdId(quotation.getSkuPdId());
                pdPackage.setPackageModes(pkg.getPackageModes());
                pdPackage.setPackageEnModes(pkg.getPackageEnModes());
                pdPackage.setNetWeight(pkg.getNetWeight());
                pdPackage.setNetWeightUnit(pkg.getNetWeightUnit());
                pdPackage.setGrossWeight(pkg.getGrossWeight());
                pdPackage.setGrossWeightUnit(pkg.getGrossWeightUnit());
                pdPackage.setPackageNetWeight(pkg.getPackageNetWeight());
                pdPackage.setPackageNetWeightUnit(pkg.getPackageNetWeightUnit());
                pdPackage.setPackageGrossWeight(pkg.getPackageGrossWeight());
                pdPackage.setPackageGrossWeightUnit(pkg.getPackageGrossWeightUnit());
                pdPackage.setPackageCount(pkg.getPackageCount());
                pdPackage.setMeterUnitName(pkg.getMeterUnitName());
                pdPackage.setPackageUnit(pkg.getPackageUnit());
                pdPackage.setLength(pkg.getLength());
                pdPackage.setWidth(pkg.getWidth());
                pdPackage.setHeight(pkg.getHeight());
                pdPackage.setVolume(pkg.getVolume());
                pdPackage.setLengthUnitName(pkg.getLengthUnitName());
                pdPackage.setVolumeUnitName(pkg.getVolumeUnitName());
                pdPackage.setRemarks(pkg.getRemarks());
                pdPackage.setRelatedType(RELATED_TYPE_SKU);
                pdPackage.setSort(pkg.getSort());
                pdPackages.add(pdPackage);
            }

            // 更新产品档案包装信息
            pdPackageService.edit(quotation.getSkuPdId(), pdPackages, RELATED_TYPE_SKU);

            log.info("同步包装信息到产品档案成功, skuPdId={}, packageCount={}", quotation.getSkuPdId(), pdPackages.size());
        }
    }

    public void deleteByInquiryIds(List<Long> inquiryIds) {
        remove(new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                .in(InqPurInquiryQuotationPackage::getPurInquiryId, inquiryIds));
    }

    public void deleteByQuotationIds(List<Long> quotationIds) {
        remove(new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                .in(InqPurInquiryQuotationPackage::getQuotationPdId, quotationIds));
    }

    /**
     * 设置报价行默认打印包装（打印所需的包裹id）
     * 入参调整为 报价信息ID + 产品档案包装id（pd_package.package_id）
     *
     * @param quotationId 报价信息ID
     * @param packageId   产品档案包装id
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> setPackagePrintData(Long quotationId, Long packageId) {
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationMapper.selectById(quotationId);
        if (quotation == null) {
            return BaseResult.ofFail(InqErrorCode.E92001);
        }
        if (Objects.isNull(packageId)) {
            return BaseResult.ofFail(InqErrorCode.E92062);
        }
        // 校验包装属于该报价行sku的产品档案包装
        if (Objects.nonNull(quotation.getSkuPdId())) {
            boolean belongs = listPackageBySkuPdId(quotation.getSkuPdId()).stream()
                    .anyMatch(p -> Objects.equals(p.getPackageId(), packageId));
            if (!belongs) {
                return BaseResult.ofFail(InqErrorCode.E92062);
            }
        }
        inqPurInquiryProductQuotationMapper.update(null, new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .eq(InqPurInquiryProductQuotation::getId, quotationId)
                .set(InqPurInquiryProductQuotation::getPrintPackageId, packageId));
        return BaseResult.ofSuccess();
    }
}
