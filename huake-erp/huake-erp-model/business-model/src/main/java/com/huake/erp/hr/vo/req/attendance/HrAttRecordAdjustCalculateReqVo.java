package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员按调整后的节点时间试算考勤结果的请求，入参结构与保存接口的时间字段一致。
 *
 * @author lwk
 * @since 2026-11-27
 */
@Getter
@Setter
@ApiModel("管理员按调整后节点时间试算考勤结果")
public class HrAttRecordAdjustCalculateReqVo {

    /**
     * 待调整的人员日结果ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "日结果ID", required = true)
    private Long id;

    /**
     * 页面读取时的乐观锁版本，版本变化说明结果已被其他操作更新。
     */
    @NotNull
    @ApiModelProperty(value = "页面读取时的乐观锁版本", required = true)
    private Integer version;

    /**
     * 页面读取时的考勤组版本ID，为空时不校验。
     */
    @ApiModelProperty("页面读取时的考勤组版本ID")
    private Long groupVersionId;

    /**
     * 上班1调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班1调整后实际时间；为空表示沿用原实际时间")
    private Date on1Time;

    /**
     * 下班1调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班1调整后实际时间；为空表示沿用原实际时间")
    private Date off1Time;

    /**
     * 上班2调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班2调整后实际时间；为空表示沿用原实际时间")
    private Date on2Time;

    /**
     * 下班2调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班2调整后实际时间；为空表示沿用原实际时间")
    private Date off2Time;

    /**
     * 上班3调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班3调整后实际时间；为空表示沿用原实际时间")
    private Date on3Time;

    /**
     * 下班3调整后实际时间；为空表示该节点沿用原实际时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班3调整后实际时间；为空表示沿用原实际时间")
    private Date off3Time;
}
