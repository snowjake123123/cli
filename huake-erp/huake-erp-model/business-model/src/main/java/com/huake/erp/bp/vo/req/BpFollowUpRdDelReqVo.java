package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 删除跟进记录参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-18
 */
@Getter
@Setter
@ToString
@ApiModel("删除跟进记录参数实体类")
public class BpFollowUpRdDelReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4802445498784748831L;

    /**
     * 业务伙伴id
     */
    @ApiModelProperty("业务伙伴id")
    @NotNull(message = "{NotNull.BpFollowUpRdDelReqVo.objId}")
    private Long objId;
    /**
     * 删除类型：删除，彻底删除
     */
    @ApiModelProperty("删除类型：0：删除，1：彻底删除")
    @NotNull(message = "{NotNull.BpFollowUpRdDelReqVo.deleteType}")
    private Integer deleteType;
    /**
     * 要删除的跟进记录
     */
    @NotNull(message = "{NotNull.BpFollowUpRdDelReqVo.records}")
    @Valid
    private List<BpFollowUpRdDelExtVo> records;

}
