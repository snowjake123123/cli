package com.huake.erp.fms.service.declaration;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclarationBatchRel;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsItem;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.declaration.vo.resp.DeclarationRecalcRowVo;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsDeclarationBatchService;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 电子报关单申报状态重算服务，供退税申报批次导入及删除联动使用。
 * <p>按出口货物报关单号联动电子报关单：回填申报批次号、申报年月并重算申报状态，
 * 申报数量按报关单号和商品代码前8位跨批次累加（不含暂不办理行），
 * 单个HS项：聚合申报数量≥该HS商品行数量合计为已申报、等于0为未申报、其余为部分申报；
 * 报关单级：所有HS项均已申报为全部申报、均未申报为未申报、其余为部分申报；
 * 该报关单被申报过的全部批次记入关联表，主表单值列取批次号最小的主批次（与文件行顺序无关）；
 * 无申报批次时清空回填字段并清空关联行。报关单在系统内不存在时跳过关联。</p>
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Service
public class FmsTaxRefundDeclarationRecalcService {

    private static final int PRODUCT_CODE_PREFIX_LENGTH = 8;

    @Resource
    private FmsTaxRefundCustomsDeclarationMapper customsDeclarationMapper;
    @Resource
    private FmsTaxRefundDeclarationItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsItemMapper customsItemMapper;
    @Resource
    private FmsTaxRefundCustomsDeclarationBatchService customsDeclarationBatchService;

    /**
     * 按报关单号集合重算电子报关单的申报状态、申报年月与申报批次号。
     * <p>受影响报关单、申报明细与报关商品明细均一次批量查出后在内存分组，避免按报关单循环查询产生 N+1。
     * 调用方先完成申报明细的替换或删除，再按库中现状重算并回写。</p>
     *
     * @param orgId        组织ID
     * @param user         当前登录用户，提供租户与审计字段
     * @param sysCustomsNos 受影响的电子报关单号（去除商品项号）集合
     */
    public void recalcBySysCustomsNos(Long orgId, SecurityUserInfo user, Collection<String> sysCustomsNos) {
        if (CollUtil.isEmpty(sysCustomsNos)) {
            return;
        }
        List<String> customsNoList = new ArrayList<>(sysCustomsNos);
        // 1. 受影响报关单一次查出
        List<FmsTaxRefundCustomsDeclaration> declarations = customsDeclarationMapper.selectByCustomsNos(orgId, customsNoList);
        if (CollUtil.isEmpty(declarations)) {
            return;
        }
        // 2. 申报明细（含批次归属）一次查出后在内存按报关单号分组；是否暂不办理只影响数量口径
        Map<String, List<DeclarationRecalcRowVo>> recalcRowsByCustomsNo = itemMapper
                .selectRecalcRows(orgId, customsNoList).stream()
                .collect(Collectors.groupingBy(row -> CharSequenceUtil.blankToDefault(row.getSysCustomsNo(), ""),
                        LinkedHashMap::new, Collectors.toList()));
        // 3. 报关商品明细一次查出后在内存按报关单分组
        Map<Long, List<FmsTaxRefundCustomsItem>> customsItemsByDeclarationId = customsItemMapper
                .selectByDeclarationIds(orgId, declarations.stream()
                        .map(FmsTaxRefundCustomsDeclaration::getId).collect(Collectors.toList()))
                .stream()
                .collect(Collectors.groupingBy(FmsTaxRefundCustomsItem::getCustomsDeclarationId,
                        LinkedHashMap::new, Collectors.toList()));

        // 关联行按报关单整体重建：本次涉及的全部报关单一次性删除后重建，各只发一次批量语句
        List<Long> declarationIds = declarations.stream()
                .map(FmsTaxRefundCustomsDeclaration::getId).collect(Collectors.toList());
        List<FmsTaxRefundCustomsDeclarationBatchRel> allBatchRelations = new ArrayList<>();

        for (FmsTaxRefundCustomsDeclaration declaration : declarations) {
            List<DeclarationRecalcRowVo> recalcRows = recalcRowsByCustomsNo
                    .getOrDefault(CharSequenceUtil.blankToDefault(declaration.getCustomsNo(), ""), List.of());
            // 申报明细按出口商品代码前8位跨批次累加，暂不办理或不足8位的行不参与。
            Map<String, BigDecimal> declaredQtyByHs = new LinkedHashMap<>();
            for (DeclarationRecalcRowVo row : recalcRows) {
                if (Objects.equals(row.getSuspendFlag(), 1)) {
                    continue;
                }
                String productKey = productCodePrefix(row.getHsCode());
                if (!productKey.isEmpty()) {
                    declaredQtyByHs.merge(productKey,
                            row.getExportQuantity() == null ? BigDecimal.ZERO : row.getExportQuantity(), BigDecimal::add);
                }
            }
            // 保留 HS 编码不足8位的报关商品，使其参与未申报判定。
            Map<String, BigDecimal> customsQtyByHs = new LinkedHashMap<>();
            for (FmsTaxRefundCustomsItem item : customsItemsByDeclarationId.getOrDefault(declaration.getId(), List.of())) {
                customsQtyByHs.merge(productCodePrefix(item.getHsCode()),
                        item.getDeclaredQuantity() == null ? BigDecimal.ZERO : item.getDeclaredQuantity(), BigDecimal::add);
            }
            // 单个HS项三态判定后聚合为报关单级申报状态
            boolean allDeclared = !customsQtyByHs.isEmpty();
            boolean allUndeclared = true;
            for (Map.Entry<String, BigDecimal> hsEntry : customsQtyByHs.entrySet()) {
                BigDecimal declaredQty = declaredQtyByHs.getOrDefault(hsEntry.getKey(), BigDecimal.ZERO);
                if (declaredQty.compareTo(BigDecimal.ZERO) == 0) {
                    allDeclared = false;
                } else if (declaredQty.compareTo(hsEntry.getValue()) >= 0) {
                    allUndeclared = false;
                } else {
                    allDeclared = false;
                    allUndeclared = false;
                }
            }
            int status = allDeclared ? 2 : allUndeclared ? 0 : 1;
            // 申报批次归属：按批次去重后按批次号升序（yyyyMM+3位序号，字典序即时间序），首个为主批次
            List<DeclarationRecalcRowVo> batches = recalcRows.stream()
                    .filter(row -> Objects.nonNull(row.getBatchId()) && CharSequenceUtil.isNotBlank(row.getBatchNo()))
                    .collect(Collectors.toMap(DeclarationRecalcRowVo::getBatchId, row -> row,
                            (left, right) -> left, LinkedHashMap::new))
                    .values().stream()
                    .sorted(Comparator.comparing(DeclarationRecalcRowVo::getBatchNo))
                    .collect(Collectors.toList());
            String declarationPeriod = null;
            String mainBatchNo = null;
            if (status > 0 && CollUtil.isNotEmpty(batches)) {
                declarationPeriod = batches.get(0).getTaxPeriod();
                mainBatchNo = batches.get(0).getBatchNo();
                for (DeclarationRecalcRowVo batch : batches) {
                    FmsTaxRefundCustomsDeclarationBatchRel relation = new FmsTaxRefundCustomsDeclarationBatchRel();
                    relation.setCustomsDeclarationId(declaration.getId());
                    relation.setBatchId(batch.getBatchId());
                    relation.setBatchNo(batch.getBatchNo());
                    relation.setTaxPeriod(batch.getTaxPeriod());
                    allBatchRelations.add(relation);
                }
            }
            customsDeclarationMapper.updateDeclarationRefundInfo(declaration.getId(), orgId, status,
                    declarationPeriod, mainBatchNo);
        }
        customsDeclarationBatchService.replaceByDeclarations(user, declarationIds, allBatchRelations);
    }

    /**
     * 取商品代码去掉首尾空格后的前8位，空值或不足8位时返回空键。
     */
    private String productCodePrefix(String code) {
        String value = CharSequenceUtil.trimToEmpty(code);
        return value.length() < PRODUCT_CODE_PREFIX_LENGTH ? "" : value.substring(0, PRODUCT_CODE_PREFIX_LENGTH);
    }
}
