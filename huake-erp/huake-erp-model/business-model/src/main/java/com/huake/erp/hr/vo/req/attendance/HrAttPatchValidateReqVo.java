package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 补卡申请资格校验参数。
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("补卡申请资格校验参数")
public class HrAttPatchValidateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.HrAttPatchValidateReqVo.targetDate}")
    @ApiModelProperty("目标业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date targetDate;

    @NotNull(message = "{NotNull.HrAttPatchValidateReqVo.nodeId}")
    @ApiModelProperty("打卡节点标识（打卡节点主键）")
    private String nodeId;

    @NotNull(message = "{NotNull.HrAttPatchValidateReqVo.nodeDirection}")
    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @NotNull(message = "{NotNull.HrAttPatchValidateReqVo.patchTime}")
    @ApiModelProperty("拟补卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date patchTime;

    @NotNull(message = "{NotNull.HrAttPatchValidateReqVo.patchType}")
    @ApiModelProperty("补卡类型：1缺卡 2迟到 3早退 4正常")
    private Integer patchType;

    @ApiModelProperty("申请ID，编辑或重新提交场景排除自身占位时传入，可空")
    private Long applyId;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

}
