package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PerfIndicatorInfoManagementVo", description = "指标信息管理")
public class PerfIndicatorInfoManagementVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7991995347862718996L;

    @ApiModelProperty("标签颜色")
    private String colour;

    @NotNull(message = "{NotNull.PerfIndicatorInfoManagementVo.description}")
    @ApiModelProperty("信息值")
    private String description;

    @ApiModelProperty("信息状态")
    private Boolean status;

    @NotNull(message = "{NotNull.PerfIndicatorInfoManagementVo.type}")
    @ApiModelProperty("信息类型")
    private Integer type;

    @ApiModelProperty("排序字段")
    private Integer sort;

}
