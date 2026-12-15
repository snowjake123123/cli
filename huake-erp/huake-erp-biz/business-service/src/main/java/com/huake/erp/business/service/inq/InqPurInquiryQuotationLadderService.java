package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqPurInquiryProductQuotationMapper;
import com.huake.erp.business.dao.inq.InqPurInquiryProductSpuRecommendMapper;
import com.huake.erp.business.dao.inq.InqPurInquiryQuotationLadderMapper;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductSpuMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationLadder;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.inq.InqPurInquiryLadderPriceSaveReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.service.PdPriceSkuService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购询价单产品报价信息阶梯报价表(InqPurInquiryQuotationLadder)表服务接口
 * <p>
 * 阶梯价统一以产品档案 pd_price_sku(PdPriceSku, 按skuPdId) 为准：
 * 读取直接返回档案记录；保存按“ID保留式合并”覆盖写档案并记录差异日志。
 * 报价单本地表 biz_inq_pur_inquiry_quotation_ladder 不再读取、不再新增写入（仅保留级联删除/同步等历史能力，待删表）。
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Slf4j
@Service
public class InqPurInquiryQuotationLadderService extends ServiceImpl<InqPurInquiryQuotationLadderMapper, InqPurInquiryQuotationLadder> {

    private static final String ACTION_TITLE_EDIT_LADDER = "action.InqPurInquiryProductQuotation.editLadderPrice";

    @Resource
    private InqPurInquiryProductQuotationMapper inqPurInquiryProductQuotationMapper;
    @Resource
    private InqSaleInquiryProductSpuMapper inqSaleInquiryProductSpuMapper;
    @Resource
    private InqPurInquiryProductSpuRecommendMapper inqPurInquiryProductSpuRecommendMapper;
    @Resource
    private PdPriceSkuService pdPriceSkuService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    // ==================== 产品档案阶梯价读取 ====================

    /**
     * 按skuPdId读取产品档案阶梯价（pd_price_sku）
     *
     * @param skuPdId sku产品id
     * @return 档案阶梯价列表，无则空列表
     */
    public List<PdPriceSku> listLadderBySkuPdId(Long skuPdId) {
        if (Objects.isNull(skuPdId)) {
            return new ArrayList<>();
        }
        List<PdPriceSku> skuPriceList = pdPriceSkuService.getSkuPriceList(skuPdId);
        return skuPriceList != null ? skuPriceList : new ArrayList<>();
    }

    /**
     * 按skuPdId集合批量读取产品档案阶梯价
     *
     * @param skuPdIds sku产品id集合
     * @return key=skuPdId
     */
    public Map<Long, List<PdPriceSku>> listLadderMapBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return new HashMap<>();
        }
        return pdPriceSkuService.getSkuPriceListBySkuPdIds(skuPdIds);
    }

    /**
     * 按skuPdId集合统计产品档案阶梯价数量
     *
     * @param skuPdIds sku产品id集合
     * @return key=skuPdId, value=阶梯价行数
     */
    public Map<Long, Long> countLadderMapBySkuPdIds(List<Long> skuPdIds) {
        Map<Long, List<PdPriceSku>> map = listLadderMapBySkuPdIds(skuPdIds);
        if (CollUtil.isEmpty(map)) {
            return new HashMap<>();
        }
        Map<Long, Long> result = new HashMap<>();
        map.forEach((skuPdId, list) -> result.put(skuPdId, (long) (list == null ? 0 : list.size())));
        return result;
    }

    /**
     * 获取产品档案阶梯价（接口：采购询价单-查询报价信息的阶梯价）
     *
     * @param skuPdId sku产品id（原报价信息ID语义已变更）
     * @return 档案阶梯价列表
     */
    public BaseResult<List<PdPriceSku>> getLadderPrice(Long skuPdId) {
        if (Objects.isNull(skuPdId)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(listLadderBySkuPdId(skuPdId));
    }

    // ==================== 产品档案阶梯价保存（ID保留式合并+差异日志） ====================

    /**
     * 保存或更新阶梯价：覆盖写产品档案 pd_price_sku（同一sku内按价格类型整行替换）
     *
     * @param reqVo 保存请求参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveOrUpdateLadderPrice(InqPurInquiryLadderPriceSaveReqVo reqVo) {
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
        mergeLadderToPdArchive(quotation, reqVo.getLadderList());
        return BaseResult.ofSuccess();
    }

    /**
     * 将报价行的阶梯价合并写入产品档案 pd_price_sku。
     * 规则：
     * 1. 同一sku按价格类型唯一，提交中存在同类型多行时抛出错误；
     * 2. 带id且档案存在→按整行内容替换（值相同则不动）；
     * 3. 不带id→按价格类型匹配档案旧行（值相同沿用旧id不写）；无匹配→新增；
     * 4. 提交中不存在的旧类型→删除；
     * 5. 无任何增删改时，不落库不记录日志；有差异时记录“字段由a改为b”明细日志。
     *
     * @param quotation     报价行（须含skuPdId、所属采购询价单id，用于日志）
     * @param submittedList 提交的阶梯价列表（产品档案pd_price_sku结构）
     */
    @Transactional(rollbackFor = Exception.class)
    public void mergeLadderToPdArchive(InqPurInquiryProductQuotation quotation, List<PdPriceSku> submittedList) {
        Long skuPdId = quotation.getSkuPdId();
        if (Objects.isNull(skuPdId)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<PdPriceSku> oldRows = listLadderBySkuPdId(skuPdId);
        List<PdPriceSku> newRows = normalizeSubmitted(submittedList, skuPdId);
        if (CollUtil.isEmpty(newRows)) {
            newRows = new ArrayList<>();
        }

        // 价格类型重复校验（产品档案域约束：同一sku每种价格类型仅一行）
        List<String> typeList = newRows.stream().map(r -> normalizeType(r.getPriceType())).toList();
        if (typeList.stream().filter(Objects::nonNull).distinct().count() < typeList.stream().filter(Objects::nonNull).count()) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_ONLY_ONE);
        }

        Map<Long, PdPriceSku> oldById = oldRows.stream()
                .filter(r -> Objects.nonNull(r.getSkuPriceId()))
                .collect(Collectors.toMap(PdPriceSku::getSkuPriceId, r -> r, (a, b) -> a));
        Map<String, PdPriceSku> oldByType = new LinkedHashMap<>();
        oldRows.forEach(r -> oldByType.putIfAbsent(typeKey(r.getPriceType()), r));

        // 变更行以“删旧行+插新行”方式整行替换（保证可清空字段），值相同的行不写不记并沿用旧id
        List<PdPriceSku> insertRows = new ArrayList<>();   // 新增/变更后待插入的行（无id）
        List<Long> deleteIds = new ArrayList<>();          // 需删除的旧行（被替换或已移除）
        Map<PdPriceSku, List<FieldDiff>> updateDiffMap = new LinkedHashMap<>();
        List<PdPriceSku> deleteRows = new ArrayList<>();
        Set<Long> matchedOldIds = new java.util.HashSet<>();

        for (PdPriceSku row : newRows) {
            PdPriceSku old = null;
            if (Objects.nonNull(row.getSkuPriceId())) {
                old = oldById.get(row.getSkuPriceId());
                if (Objects.nonNull(old)) {
                    matchedOldIds.add(old.getSkuPriceId());
                }
            }
            if (Objects.isNull(old)) {
                // 未按id匹配到，尝试按价格类型匹配
                old = oldByType.get(typeKey(row.getPriceType()));
                if (Objects.nonNull(old) && !matchedOldIds.contains(old.getSkuPriceId())) {
                    matchedOldIds.add(old.getSkuPriceId());
                    row.setSkuPriceId(old.getSkuPriceId());
                }
            }
            if (Objects.isNull(old)) {
                row.setSkuPriceId(null);
                insertRows.add(row);
                continue;
            }
            List<FieldDiff> diffs = diffLadderRow(old, row);
            if (CollUtil.isEmpty(diffs)) {
                continue; // 值相同：不写不记，沿用旧id
            }
            updateDiffMap.put(row, diffs);
            deleteIds.add(old.getSkuPriceId());
            row.setSkuPriceId(null);
            insertRows.add(row);
        }
        oldRows.forEach(old -> {
            if (!matchedOldIds.contains(old.getSkuPriceId())) {
                deleteIds.add(old.getSkuPriceId());
                deleteRows.add(old);
            }
        });

        boolean hasChange = CollUtil.isNotEmpty(insertRows) || CollUtil.isNotEmpty(deleteIds);
        if (!hasChange) {
            return;
        }
        // 1. 删除被替换/被移除的旧行
        if (CollUtil.isNotEmpty(deleteIds)) {
            pdPriceSkuService.delete(deleteIds);
        }
        // 2. 新增（变更行与新增行统一按提交内容插入）
        if (CollUtil.isNotEmpty(insertRows)) {
            pdPriceSkuService.saveAll(skuPdId, insertRows);
        }
        // 3. 记录差异日志（变更行按字段记录a→b；纯新增/纯删除行单独记录，被替换的旧行不计入新增/删除日志）
        List<PdPriceSku> pureInsertRows = insertRows.stream()
                .filter(r -> !updateDiffMap.containsKey(r))
                .toList();
        recordChangeLogs(quotation, user, updateDiffMap, pureInsertRows, deleteRows);
    }

    // ==================== 阶梯价字段比较与日志 ====================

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

    private List<FieldDiff> diffLadderRow(PdPriceSku oldRow, PdPriceSku newRow) {
        List<FieldDiff> diffs = new ArrayList<>();
        diffField(diffs, "priceType", "价格类型", priceTypeText(oldRow.getPriceType()), priceTypeText(newRow.getPriceType()));
        diffField(diffs, "minCount", "最小数量", normalizeCount(oldRow.getMinCount()), normalizeCount(newRow.getMinCount()));
        diffField(diffs, "maxCount", "最大数量", normalizeCount(oldRow.getMaxCount()), normalizeCount(newRow.getMaxCount()));
        diffField(diffs, "meterUnitName", "计量单位", oldRow.getMeterUnitName(), newRow.getMeterUnitName());
        diffBigDecimal(diffs, "purchaseUnitPrice", "采购单价", oldRow.getPurchaseUnitPrice(), newRow.getPurchaseUnitPrice());
        diffBigDecimal(diffs, "saleUnitPrice", "销售单价", oldRow.getSaleUnitPrice(), newRow.getSaleUnitPrice());
        diffBigDecimal(diffs, "grossMargin", "毛利率", oldRow.getGrossMargin(), newRow.getGrossMargin());
        diffDate(diffs, "quotationValidity", "报价有效期", oldRow.getQuotationValidity(), newRow.getQuotationValidity());
        diffField(diffs, "deliveryCycle", "交货周期", oldRow.getDeliveryCycle() == null ? null : String.valueOf(oldRow.getDeliveryCycle()),
                newRow.getDeliveryCycle() == null ? null : String.valueOf(newRow.getDeliveryCycle()));
        diffField(diffs, "remarks", "备注", oldRow.getRemarks(), newRow.getRemarks());
        return diffs;
    }

    private void diffField(List<FieldDiff> diffs, String key, String label, String oldValue, String newValue) {
        if (!Objects.equals(trimToNull(oldValue), trimToNull(newValue))) {
            diffs.add(new FieldDiff(key, label, trimToNull(oldValue), trimToNull(newValue)));
        }
    }

    private void diffBigDecimal(List<FieldDiff> diffs, String key, String label, BigDecimal oldValue, BigDecimal newValue) {
        String oldStr = oldValue == null ? null : oldValue.toPlainString();
        String newStr = newValue == null ? null : newValue.toPlainString();
        boolean same = oldValue == null ? newValue == null : (newValue != null && oldValue.compareTo(newValue) == 0);
        if (!same) {
            diffs.add(new FieldDiff(key, label, oldStr, newStr));
        }
    }

    private void diffDate(List<FieldDiff> diffs, String key, String label, Date oldValue, Date newValue) {
        String oldStr = oldValue == null ? null : cn.hutool.core.date.DateUtil.formatDate(oldValue);
        String newStr = newValue == null ? null : cn.hutool.core.date.DateUtil.formatDate(newValue);
        if (!Objects.equals(oldStr, newStr)) {
            diffs.add(new FieldDiff(key, label, oldStr, newStr));
        }
    }

    private void recordChangeLogs(InqPurInquiryProductQuotation quotation, SimpleUserInfo user,
                                  Map<PdPriceSku, List<FieldDiff>> updateDiffMap,
                                  List<PdPriceSku> insertRows, List<PdPriceSku> deleteRows) {
        try {
            Long inquiryId = quotation.getInquiryId();
            String detailIdentifier = resolveProductName(quotation);
            String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();
            List<SysFieldChangeLog> logs = new ArrayList<>();
            updateDiffMap.forEach((row, diffs) -> {
                String rowDesc = ladderRowDesc(row);
                for (FieldDiff diff : diffs) {
                    SysFieldChangeLog changeLog = buildLog(inquiryId, detailIdentifier, batchId,
                            FieldChangeActionType.UPDATE.getCode(), diff.fieldKey, diff.fieldLabel + "(" + rowDesc + ")",
                            diff.oldValue, diff.newValue);
                    logs.add(changeLog);
                }
            });
            for (PdPriceSku row : insertRows) {
                logs.add(buildLog(inquiryId, detailIdentifier, batchId, FieldChangeActionType.CREATE.getCode(),
                        "ladderPrice", "新增阶梯价", "", ladderRowDesc(row)));
            }
            for (PdPriceSku row : deleteRows) {
                logs.add(buildLog(inquiryId, detailIdentifier, batchId, FieldChangeActionType.DELETE.getCode(),
                        "ladderPrice", "删除阶梯价", ladderRowDesc(row), ""));
            }
            logs.forEach(v -> fieldChangeLogService.recordOperationLog(user, v));
        } catch (Exception e) {
            log.error("记录阶梯价档案变更日志失败: quotationId={}", quotation.getId(), e);
        }
    }

    private SysFieldChangeLog buildLog(Long inquiryId, String detailIdentifier, String batchId, String actionType,
                                       String fieldKey, String fieldLabel, String oldValue, String newValue) {
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setBatchId(batchId);
        changeLog.setActionType(actionType);
        changeLog.setActionTitle(ACTION_TITLE_EDIT_LADDER);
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

    private String ladderRowDesc(PdPriceSku row) {
        if (row == null) {
            return "";
        }
        String type = priceTypeText(row.getPriceType());
        String min = normalizeCount(row.getMinCount());
        String max = normalizeCount(row.getMaxCount());
        return "价格类型:" + (type == null ? "-" : type) + ",数量区间:" + (min == null ? "-" : min) + "~" + (max == null ? "-" : max);
    }

    private String priceTypeText(String priceType) {
        String type = trimToNull(priceType);
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "0" -> "样品";
            case "1" -> "小批量";
            case "2" -> "大批量";
            default -> type;
        };
    }

    /**
     * 归一化提交的阶梯价行：空id归零、数量字符串数字归一化、类型归一化、补齐skuPdId
     */
    private List<PdPriceSku> normalizeSubmitted(List<PdPriceSku> submittedList, Long skuPdId) {
        List<PdPriceSku> result = new ArrayList<>();
        if (CollUtil.isEmpty(submittedList)) {
            return result;
        }
        for (PdPriceSku row : submittedList) {
            if (row == null) {
                continue;
            }
            if (row.getSkuPriceId() != null && row.getSkuPriceId() == 0L) {
                row.setSkuPriceId(null);
            }
            row.setPriceType(normalizeType(row.getPriceType()));
            row.setMinCount(normalizeCount(row.getMinCount()));
            row.setMaxCount(normalizeCount(row.getMaxCount()));
            row.setSkuPdId(skuPdId);
            result.add(row);
        }
        return result;
    }

    private String normalizeType(String priceType) {
        String value = trimToNull(priceType);
        if (value == null) {
            return null;
        }
        return NumberUtil.isInteger(value) ? String.valueOf(Integer.parseInt(value)) : value;
    }

    private String normalizeCount(String count) {
        String value = trimToNull(count);
        if (value == null) {
            return null;
        }
        if (NumberUtil.isNumber(value)) {
            return new BigDecimal(value).stripTrailingZeros().toPlainString();
        }
        return value;
    }

    private String typeKey(String priceType) {
        return normalizeType(priceType);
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
     * 查询报价单本地阶梯价（历史数据保留用）
     */
    public List<InqPurInquiryQuotationLadder> queryLadderByQuotationIds(List<Long> quotationPdIds) {
        if (CollUtil.isEmpty(quotationPdIds)) {
            return new ArrayList<>();
        }
        return list(new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                .in(InqPurInquiryQuotationLadder::getQuotationPdId, quotationPdIds)
                .orderByAsc(InqPurInquiryQuotationLadder::getSort));
    }

    /**
     * 同步阶梯价到产品档案
     * 在采购询价单状态变为"已完成"时调用（历史报价单本地阶梯价回填档案）
     *
     * @param purInquiryIds 采购询价单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncLadderPriceToPdArchive(Set<Long> purInquiryIds) {
        if (CollUtil.isEmpty(purInquiryIds)) {
            return;
        }

        // 查询需要同步的报价信息（isSync=1）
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

        // 查询阶梯价
        List<InqPurInquiryQuotationLadder> allLadderList = list(new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                .in(InqPurInquiryQuotationLadder::getQuotationPdId, quotationPdIds));

        // 按报价信息ID分组
        Map<Long, List<InqPurInquiryQuotationLadder>> ladderMap = allLadderList.stream()
                .collect(Collectors.groupingBy(InqPurInquiryQuotationLadder::getQuotationPdId));

        // 遍历每个报价信息，同步到产品档案
        for (InqPurInquiryProductQuotation quotation : quotationList) {
            List<InqPurInquiryQuotationLadder> ladderList = ladderMap.get(quotation.getId());
            if (CollUtil.isEmpty(ladderList)) {
                continue;
            }

            // 转换为产品档案阶梯价格式
            List<PdPriceSku> priceList = new ArrayList<>();
            for (InqPurInquiryQuotationLadder ladder : ladderList) {
                PdPriceSku priceSku = new PdPriceSku();
                priceSku.setSkuPdId(quotation.getSkuPdId());
                priceSku.setPriceType(ladder.getPriceType() != null ? String.valueOf(ladder.getPriceType()) : null);
                priceSku.setMinCount(Objects.nonNull(ladder.getMinCount())
                        ? ladder.getMinCount().stripTrailingZeros().toPlainString() : null);
                priceSku.setMaxCount(Objects.nonNull(ladder.getMaxCount())
                        ? ladder.getMaxCount().stripTrailingZeros().toPlainString() : null);
                priceSku.setMeterUnitName(ladder.getMeterUnitName());
                priceSku.setPurchaseUnitPrice(ladder.getPurchaseUnitPrice());
                priceSku.setSaleUnitPrice(ladder.getSaleUnitPrice());
                priceSku.setGrossMargin(ladder.getGrossMargin());
                priceSku.setQuotationValidity(ladder.getQuotationValidity());
                priceSku.setDeliveryCycle(ladder.getDeliveryCycle());
                priceSku.setRemarks(ladder.getRemarks());
                priceList.add(priceSku);
            }

            // 更新产品档案阶梯价
            pdPriceSkuService.updateBatch(quotation.getSkuPdId(), priceList);

            log.info("同步阶梯价到产品档案成功, skuPdId={}, ladderCount={}", quotation.getSkuPdId(), priceList.size());
        }
    }

    public void deleteByInquiryIds(List<Long> inquiryIds) {
        remove(new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                .in(InqPurInquiryQuotationLadder::getPurInquiryId, inquiryIds));
    }

    public void deleteByQuotationIds(List<Long> pdInfoIdList) {
        remove(new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                .in(InqPurInquiryQuotationLadder::getQuotationPdId, pdInfoIdList));
    }
}
