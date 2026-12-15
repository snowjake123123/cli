package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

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
@ApiModel(value = "MPerfIndicatorWeightStatusVo", description = "系统内置指标权重状态关联表")
public class MPerfIndicatorWeightStatusVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1265106162620094685L;

    @ApiModelProperty("状态")
    private Boolean status;

}
