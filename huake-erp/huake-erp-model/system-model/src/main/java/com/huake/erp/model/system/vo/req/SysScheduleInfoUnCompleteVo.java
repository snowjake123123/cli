package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 未完成日程数据查询
 *
 * @author heyangyang
 * @since 2025-12-18
 */

@Getter
@Setter
public class SysScheduleInfoUnCompleteVo implements Serializable {

    @ApiModelProperty("跳转目标类型")
    private Integer targetType;

    @ApiModelProperty("跳转目标集合")
    private List<SysScheduleInfoTargetVo> targetList;

    @ApiModelProperty("时间筛选范围结束")
    private Date calendarTimeEnd;

}
