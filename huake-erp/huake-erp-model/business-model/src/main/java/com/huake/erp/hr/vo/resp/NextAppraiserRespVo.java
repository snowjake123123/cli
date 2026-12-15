package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 下个评分人信息
 *
 * @author heyangyang
 * @since 2024-08-23
 */
@Getter
@Setter
@ToString
@ApiModel(description = "下个评分人信息", value = "NextAppraiserRespVo")
public class NextAppraiserRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4335729840711434371L;

    @ApiModelProperty("下个评估人id")
    private Long appraiserId;

    @ApiModelProperty("下个评估人姓名")
    private String appraiserName;

    @ApiModelProperty("评分人下标")
    private Integer subscript;

    @ApiModelProperty("下个人的占比信息获取")
    private Integer primaryProportion = 0;

    @ApiModelProperty("多个人的占比信息获取(存不存在累加占比)")
    private Integer secondaryProportion = 0;

    @ApiModelProperty("失效时间")
    private Integer scoreDeadline;

}
