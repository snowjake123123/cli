package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 管理员调整固定班次槽的实际时间，节点结果和日汇总由服务端统一重算。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("管理员调整考勤固定槽请求")
public class HrAttRecordAdjustReqVo {

    /**
     * 待调整的人员日结果ID。
     */
    @NotNull
    @ApiModelProperty(value = "日结果ID", required = true)
    private Long id;

    /**
     * 当前乐观锁版本，防止过期页面覆盖新结果。
     */
    @NotNull
    @ApiModelProperty(value = "当前乐观锁版本", required = true)
    private Integer version;

    /**
     * 上班1调整后实际时间；为空时不调整，六个时间字段至少填写一个。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班1调整后实际时间；为空时不调整，六个时间字段至少填写一个")
    private Date on1Time;

    /**
     * 下班1调整后实际时间；为空时不调整。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班1调整后实际时间；为空时不调整")
    private Date off1Time;

    /**
     * 上班2调整后实际时间；为空时不调整。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班2调整后实际时间；为空时不调整")
    private Date on2Time;

    /**
     * 下班2调整后实际时间；为空时不调整。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班2调整后实际时间；为空时不调整")
    private Date off2Time;

    /**
     * 上班3调整后实际时间；为空时不调整。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班3调整后实际时间；为空时不调整")
    private Date on3Time;

    /**
     * 下班3调整后实际时间；为空时不调整。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班3调整后实际时间；为空时不调整")
    private Date off3Time;

    /**
     * 调整原因，写入审计记录。
     */
    @NotBlank
    @ApiModelProperty(value = "调整原因", required = true)
    private String reason;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

}
