package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 原因分组中的所属人员、适用期限或来源记录数；日程保留实际被指派人。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupOwnerRespVo", description = "待跟进原因所属人员")
public class CrmFollowupOwnerRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 原因所属人员 ID；团队日程为实际被指派人。
     */
    @ApiModelProperty("原因所属人员 ID")
    private Long userId;

    /**
     * 原因所属人员当前姓名；团队日程为实际被指派人。
     */
    @ApiModelProperty("原因所属人员姓名")
    private String userName;

    /**
     * 可确认的来源记录数；旧原因和期限原因不提供该值。
     */
    @ApiModelProperty("当前有效来源记录数")
    private Long recordCount;

    /**
     * 当前人员命中的未跟进或未下单规则期限，单位为天；其他原因或期限未知时为空。
     */
    @ApiModelProperty("当前人员适用的规则期限天数")
    private Integer thresholdDays;

    /**
     * 期限或日程进入提醒范围的时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提醒开始时间")
    private Date warningAt;

    /**
     * 期限或日程的业务截止时间。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("业务截止时间")
    private Date deadlineAt;
}
