package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 节假日分页列表响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("节假日分页列表响应")
public class HrAttHolidayPageRespVo {

    @ApiModelProperty("主键ID（当前生效版本行）")
    private Long id;

    @ApiModelProperty("节日名称")
    private String holidayName;

    @ApiModelProperty("来源：1法定生成 2手动新建")
    private Integer source;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("状态：0启用 1停用")
    private Integer status;

    @ApiModelProperty("连续假期第一天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("连续假期最后一天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    /**
     * 节假日日期区间，去重升序，连续两日及以上合并；首末相同表示单日。
     */
    @ApiModelProperty("节假日日期区间，按开始日期升序；连续日期合并，首末相同表示单日")
    private List<HrAttHolidayDateRangeRespVo> festivalDates;

    /**
     * 休息日日期区间，独立于节假日合并，首末相同表示单日。
     */
    @ApiModelProperty("休息日日期区间，按开始日期升序；连续日期合并，首末相同表示单日")
    private List<HrAttHolidayDateRangeRespVo> restDates;

    @ApiModelProperty("调休上班日期集合，升序")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private List<Date> swapWorkDates;

    @ApiModelProperty("创建人姓名，系统生成为「系统创建」（操作人 -1）")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("最近修改人姓名，系统生成为「系统创建」（操作人 -1）")
    private String updateName;

    @ApiModelProperty("最近修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
