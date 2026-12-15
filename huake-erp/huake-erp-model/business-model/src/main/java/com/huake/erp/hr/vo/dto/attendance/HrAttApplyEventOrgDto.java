package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 考勤申请可靠事件待处理组织分布。
 *
 * <p>兜底调度跨租户扫描事件表得到，仅包含租户与组织定位信息；
 * 后续逐组织恢复上下文处理，本结果不含任何业务明细。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Getter
@Setter
public class HrAttApplyEventOrgDto {

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 组织ID
     */
    private Long orgId;
}
