package com.huake.erp.print.common;

import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.util.List;
import java.util.Map;

/**
 * 所有单据共用的打印数据，各单据只定义自己的那一块（例如 order）
 *
 * @param org       公司
 * @param preparer  制单人
 * @param meta      打印信息
 * @param approvals 审批记录
 * @param seals     印章编码 → 图片地址（字典里单独列出，不是字段分组）；单据不给章时为 null
 * @author kian
 * @since 2026-11-02
 */
public record PrintCommon(
        @PrintGroup(name = "公司", nameEn = "Company") CompanyPart org,
        @PrintGroup(name = "制单人", nameEn = "Prepared by") PreparerPart preparer,
        @PrintGroup(name = "打印信息", nameEn = "Print Info") PrintMeta meta,
        @PrintList(name = "审批记录", nameEn = "Approvals") List<ApprovalRecord> approvals,
        Map<String, String> seals) {
}
