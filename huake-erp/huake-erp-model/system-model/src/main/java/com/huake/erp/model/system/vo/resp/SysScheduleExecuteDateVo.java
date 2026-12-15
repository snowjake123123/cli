package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author xiaokang
 * @since 2023-08-05
 */
@Data
@ApiModel(value = "SysScheduleExecuteDateVo", description = "日程执行日期VO")
public class SysScheduleExecuteDateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8975525053846177418L;

    @ApiModelProperty("日程执行时间")
    private Date executeTime;
}
