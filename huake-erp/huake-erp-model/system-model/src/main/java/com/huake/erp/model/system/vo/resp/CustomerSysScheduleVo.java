package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;


@Setter
@Getter
@ToString
@ApiModel(value = "CustomerSysScheduleVo", description = "客户日程记录Vo")
@NoArgsConstructor
public class CustomerSysScheduleVo extends BaseVo {

    @ApiModelProperty("日程id")
    private Long scheduleId;

    /**
     * 当前记录对应的执行实例，用于打开正确的日程时间。
     */
    @ApiModelProperty("日程执行实例 ID")
    private Long executeId;

    @ApiModelProperty("日程内容")
    private String scheduleContent;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("日程时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date calendarTime;

    @ApiModelProperty("登陆人日程状态 0未完成 1已完成")
    private Integer userScheduleStatus;
}
