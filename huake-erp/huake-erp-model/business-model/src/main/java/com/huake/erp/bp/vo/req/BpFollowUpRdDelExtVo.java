package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 业务伙伴跟进记录删除参数扩展实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-19
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴跟进记录删除参数扩展实体类")
public class BpFollowUpRdDelExtVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1735122238621999711L;

    @ApiModelProperty("记录id")
    @NotNull(message = "{NotNull.BpFollowUpRdDelExtVo.recordId}")
    private Long recordId;

    @ApiModelProperty("关联id（供货商/承运商/服务商id）")
    private Long objId;

    @ApiModelProperty("关联类型;0：供货商，1：承运商，2：服务商")
    private Integer objType;

    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录")
    @NotNull(message = "{NotNull.BpFollowUpRdDelExtVo.recordType}")
    private Integer recordType;

    @ApiModelProperty("联系方向;1:进，2:出")
    @NotNull(message = "{NotNull.BpFollowUpRdDelExtVo.isInto}")
    private Integer isInto;

    @ApiModelProperty("邮件分发类型;0：原始邮件，1：线索邮件，3：分发邮件")
    private Integer dispenseType;

}
