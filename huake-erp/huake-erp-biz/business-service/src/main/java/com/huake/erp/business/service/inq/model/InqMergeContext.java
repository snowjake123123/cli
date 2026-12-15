package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import lombok.Getter;
import lombok.Setter;

/**
 * 同一快照下计算的双单合并资料与执行计划。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
public class InqMergeContext {

    /**
     * 待物理删除的手动新增单。
     */
    private InqPurInquirySheet source;

    /**
     * 保留单，可为同制单人手动新增单或正式单。
     */
    private InqPurInquirySheet target;

    /**
     * 锁后或只读 RR 一致快照资料。
     */
    private InqInquirySnapshot data;

    /**
     * 确定性计划。
     */
    private InqMergePlan plan;

}
