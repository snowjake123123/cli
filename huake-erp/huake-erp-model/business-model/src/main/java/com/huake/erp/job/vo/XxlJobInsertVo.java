package com.huake.erp.job.vo;

import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * xxlJob新增Vo
 *
 * @author lwk
 * @date 2025/02/14
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XxlJobInsertVo {

    /**
     * 业务id
     */
    private Long objectId;
    /**
     * 业务类型枚举
     */
    private ScheduleObjTypeEnum objTypeEnum;
    /**
     * 触发时间
     */
    private Date triggerTime;
}
