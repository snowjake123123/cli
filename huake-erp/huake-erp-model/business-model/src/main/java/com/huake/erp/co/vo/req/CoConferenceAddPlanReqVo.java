package com.huake.erp.co.vo.req;

import com.huake.erp.co.vo.req.plan.CoPlanManageEditVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 会议详情-新增计划
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-19
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("会议详情-新增任务")
public class CoConferenceAddPlanReqVo extends CoPlanManageEditVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7170102213681702701L;

    @NotNull(message = "{NotNull.CoConferenceAddPlanReqVo.id}")
    @ApiModelProperty("关联主体id")
    private Long id;

    /**
     * CoConferenceRelatedDocTypeEnum
     */
    @ApiModelProperty("关联项类型,0：会议，1：纪要，2：决议，3：复盘")
    private Integer idType;

}
