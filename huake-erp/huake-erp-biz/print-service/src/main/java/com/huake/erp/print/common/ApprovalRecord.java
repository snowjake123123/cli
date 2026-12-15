package com.huake.erp.print.common;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 一条审批通过的记录（只取最近一次审批流程里同意的节点）
 *
 * @param node      审批节点
 * @param approver  审批人
 * @param approverEn 审批人（英文；没填时同中文）
 * @param comment   审批意见
 * @param time      审批时间（yyyy-MM-dd HH:mm）
 * @param signature 审批人的电子签名图片地址，没设置时为空
 * @author kian
 * @since 2026-11-02
 */
public record ApprovalRecord(
        @PrintField(name = "审批节点", nameEn = "Step") String node,
        @PrintField(name = "审批人", nameEn = "Approver", en = true) String approver,
        String approverEn,
        @PrintField(name = "审批意见", nameEn = "Comment") String comment,
        @PrintField(name = "审批时间", nameEn = "Time", type = FieldType.DATE) String time,
        @PrintField(name = "审批签名", nameEn = "Signature", type = FieldType.IMAGE) String signature) {
}
