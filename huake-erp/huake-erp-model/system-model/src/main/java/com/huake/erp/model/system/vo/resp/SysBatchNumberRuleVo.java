package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2022-11-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysBatchNumberRuleVo", description = "SysBatchNumberRuleVo对象")
public class SysBatchNumberRuleVo {

    @ApiModelProperty("编码规则Id")
    private String batchId;

    @ApiModelProperty("编码分段")
    private Integer section;

    @ApiModelProperty("分隔符")
    private String delimiterCharacter;

    @ApiModelProperty("编码规则预览值")
    private String codePreview;

    /**
     * 编码规则状态 0启用 1禁用
     */
    @ApiModelProperty("编码规则状态")
    private Integer codeStatus;

    @ApiModelProperty("备注")
    private String remarks;
}
