package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 节假日详情响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("节假日详情响应")
public class HrAttHolidayDetailRespVo {

    @ApiModelProperty("主键ID（当前生效版本行）")
    private Long id;

    @FieldName("节日名称")
    @ApiModelProperty("节日名称")
    private String holidayName;

    @FieldName("所属年份")
    @ApiModelProperty("所属年份")
    @HrAttLogValue(unit = "年")
    private Integer year;

    @ApiModelProperty("来源：1法定生成 2手动新建")
    private Integer source;

    @FieldName("状态")
    @HrAttLogValue(options = {"0=启用", "1=停用"})
    @ApiModelProperty("状态：0启用 1停用")
    private Integer status;

    @FieldName("连续假期第一天")
    @ApiModelProperty("连续假期第一天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @FieldName("连续假期最后一天")
    @ApiModelProperty("连续假期最后一天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    /**
     * 节假日日期集合，去重升序。
     */
    @FieldName("节假日日期集合")
    @ApiModelProperty("节假日日期集合，升序")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private List<Date> festivalDates;

    /**
     * 连休休息日期，必须位于假期起止日期内，且与节假日、调休上班日互斥。
     */
    @FieldName("休息日日期集合")
    @ApiModelProperty("休息日日期集合，不得与节假日、调休上班日期重复，升序")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private List<Date> restDates;

    @FieldName("调休上班日期集合")
    @ApiModelProperty("调休上班日期集合，升序")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private List<Date> swapWorkDates;

    @FieldName("说明")
    @ApiModelProperty("说明")
    private String remark;

    @ApiModelProperty("版本号（并发 CAS 防覆盖凭据，回显给前端保存时回传）")
    private Integer versionNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次创建时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最近修改时间")
    private Date updateTime;
}
