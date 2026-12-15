package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出差申请保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("出差申请保存参数")
@EqualsAndHashCode(callSuper = true)
public class HrAttTravelSaveReqVo extends HrAttApplySaveBaseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4753834360660245562L;

    @Valid
    @ApiModelProperty("出差行程，至少一行")
    private List<HrAttTravelSegmentReqVo> segments;

    @Valid
    @ApiModelProperty("关联业务对象")
    private List<HrAttTravelObjectReqVo> objects;

    @Valid
    @ApiModelProperty("关联差旅报销单")
    private List<HrAttTravelExpenseReqVo> expenses;

    @Valid
    @ApiModelProperty("同行人")
    private List<HrAttApplyPersonReqVo> companions;
}
