package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Null;
import javax.validation.constraints.Size;
import java.util.Date;
import java.util.List;

/**
 * 节假日保存请求（新增/修改共用，按 InsertGroup/UpdateGroup 分组校验）。
 *
 * <p>仅手动新建记录可保存；法定生成不提供修改入口。
 * 已开始的手动记录仅允许修改名称与说明（日期字段由服务端忽略）。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("节假日保存请求")
public class HrAttHolidaySaveReqVo {

    @Null(groups = InsertGroup.class, message = "{Null.HrAttHolidaySaveReqVo.id}")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttHolidaySaveReqVo.id}")
    @ApiModelProperty("主键ID（修改时必填，新增不传）")
    private Long id;

    @ApiModelProperty("版本号（打开页面时回显、修改时回传，并发 CAS 防覆盖凭据；新增不传）")
    private Integer versionNo;

    @NotBlank(message = "{NotBlank.HrAttHolidaySaveReqVo.holidayName}")
    @Size(min = 1, max = 30, message = "{Size.HrAttHolidaySaveReqVo.holidayName}")
    @ApiModelProperty("节日名称，1~30字，同年度内不重名")
    private String holidayName;

    @NotNull(message = "{NotNull.HrAttHolidaySaveReqVo.startDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("连续假期第一天")
    private Date startDate;

    @NotNull(message = "{NotNull.HrAttHolidaySaveReqVo.endDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("连续假期最后一天")
    private Date endDate;

    /**
     * 节假日日期，保留原有必填限制。
     */
    @NotEmpty(message = "{NotEmpty.HrAttHolidaySaveReqVo.festivalDates}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("节假日日期集合，必须落在开始日期与结束日期之间（含边界）")
    private List<Date> festivalDates;

    /**
     * 连休休息日期，必须位于假期起止日期内，且与节假日、调休上班日互斥。
     */
    @ApiModelProperty("休息日日期集合，不得与节假日、调休上班日期重复，升序")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private List<Date> restDates;

    /**
     * 调休上班日期，可在假期区间外，但不得与节假日或休息日重复。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("调休上班日期集合，每个日期须晚于今天、年份为当前年或下一年，不得与节假日、休息日日期重复")
    private List<Date> swapWorkDates;

    @Size(max = 500, message = "{Size.HrAttHolidaySaveReqVo.remark}")
    @ApiModelProperty("说明，0~500字")
    private String remark;
}
