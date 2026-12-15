package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定业务日调整记录的展示摘要。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("指定业务日调整记录的展示摘要")
public class HrAttRecordAdjustmentRespVo {

    /**
     * 调整记录ID。
     */
    @ApiModelProperty("调整记录ID")
    private Long id;

    /**
     * 调整单号。
     */
    @ApiModelProperty("调整单号")
    private String adjustCode;

    /**
     * 操作人ID。
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人姓名快照。
     */
    @ApiModelProperty("操作人姓名快照")
    private String operatorName;

    /**
     * 实际操作时间，上海时区。
     */
    @ApiModelProperty("实际操作时间，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 调整原因。
     */
    @ApiModelProperty("调整原因")
    private String reason;

    /**
     * 本次指定槽结果或人工标记发生改变的差异。
     */
    @ApiModelProperty("本次指定槽结果或人工标记发生改变的差异")
    private List<HrAttRecordAdjustmentChangeRespVo> changes;
}
