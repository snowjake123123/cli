package com.huake.erp.model.system.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;


/**
 * 日程日期VO
 *
 * @author xiaokang
 * @since 2023-08-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
@ApiModel(value = "ScheduleDateVo", description = "日程日期VO")
public class ScheduleDateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -998732600521620938L;

    @ApiModelProperty("日期")
    private String date;

    @ApiModelProperty("日程")
    private List<SysScheduleInfo> schedules = Lists.newArrayList();

    @ApiModelProperty("节日")
    private List<SysCalendarHolidayVo> holidays = Lists.newArrayList();

}
