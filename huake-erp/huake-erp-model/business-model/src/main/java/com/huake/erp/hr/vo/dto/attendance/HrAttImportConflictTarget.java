package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 导入来源行对应的已落账冲突目标，仅在服务端保存。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Getter
@Setter
public class HrAttImportConflictTarget {
    /**
     * 来源行ID。
     */
    private Long rowId;
    /**
     * 已有日结果或申请ID。
     */
    private Long targetId;
    /**
     * 数据来源，只有2钉钉允许覆盖。
     */
    private Integer source;
    /**
     * 占号申请的来源批次，仅用于区分同批编号重复提示。
     */
    private Long sourceBatchId;
}
