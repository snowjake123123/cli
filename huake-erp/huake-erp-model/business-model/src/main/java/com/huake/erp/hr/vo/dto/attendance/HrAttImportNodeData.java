package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;
import java.util.Date;

/**
 * 外部每日统计的一处上下班点位，不借用当前班次规则。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Getter
@Setter
public class HrAttImportNodeData {
    /**
     * 来源班次段号，1至3。
     */
    private Integer segmentNo;
    /**
     * 方向：1上班、2下班。
     */
    private Integer direction;
    /**
     * 来源可确定的应打卡时间，可空。
     */
    private Date scheduledTime;
    /**
     * 来源基础班次端点；有申请时不把它冒充申请推移后的真实应卡时间。
     */
    private Date shiftScheduledTime;
    /**
     * 来源实际打卡时间，可空。
     */
    private Date actualTime;
    /**
     * 来源节点结果，不重新判定时间阈值。
     */
    private Integer result;
    /**
     * 来源豁免类型：1请假、2外出、3出差，其他为空。
     */
    private Integer exemptType;
}
