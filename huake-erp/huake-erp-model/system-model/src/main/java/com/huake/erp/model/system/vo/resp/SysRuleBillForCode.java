package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-09-22
 */
@Data
@ApiModel(value = "SysRuleBillForCode", description = "编码规则-系统单据")
public class SysRuleBillForCode implements Serializable {
    @Serial
    private static final long serialVersionUID = 6888733552021735864L;

    @ApiModelProperty(value = "单据ID")
    private Long id;

    @ApiModelProperty(value = "单据代码", required = true)
    private String billCode;

    @ApiModelProperty(value = "单据名称", required = true)
    private String billName;

    @ApiModelProperty(value = "可否绑定新编码规则 true-可绑定，false-不可绑定，已被其他编码规则使用", required = true)
    private Boolean isBindEnabled;
}
