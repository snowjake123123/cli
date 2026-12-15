package com.huake.erp.business.internal.model;

import java.util.List;

/**
 * 已校验数量合计的销售变更方案；执行前还需确定具体入库实收明细和撤拣配请求。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param groups 各已提交供货计划SKU变更后的标品、赠品数量
 * @param sources 各变化供货来源的saleNum及保留已入库数量
 * @param unsubmitted 每个原销售产品行尚未提交供货的需求数量，多张草稿共用，不重复分配
 */
public record SaleChangeQuantityPlan(List<SaleChangeQuantityTarget> groups,
                                     List<SaleChangeQuantityTarget> sources,
                                     List<SaleChangeQuantityTarget> unsubmitted) {
}
