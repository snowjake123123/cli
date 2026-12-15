package com.huake.erp.print.doc.change;

import java.util.Map;

/**
 * 订单快照里产品或费用的一行
 *
 * @param label   变更明细里的对象名（产品「编码 名称」，费用名称）
 * @param labelEn 对象名（英文）
 * @param values  参与对比的项（中文项名 → 显示值）；为空表示只用于打印、不参与对比（产品里带出的赠品行）
 * @param line    变更后产品打印用的行（费用为空）
 * @param charge  变更后费用打印用的行（产品为空）
 * @author kian
 * @since 2026-11-07
 */
public record ChangeRow(String label, String labelEn, Map<String, String> values, ChangeLine line, ChangeCharge charge) {
}
