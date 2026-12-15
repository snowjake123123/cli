package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2022-11-22
 */

@Getter
@Setter
@ToString
@ApiModel(value = "SysCodeRuleVo", description = "SysCodeRuleVo对象")
public class SysCodeRuleVo {

    @ApiModelProperty("编码规则Id")
    private Long codeId;

    @ApiModelProperty("模版单据Id")
    private String billId;

    @ApiModelProperty
    private String billName;

    @ApiModelProperty("编码分段")
    private Integer section;

    @ApiModelProperty("分隔符")
    private String delimiterCharacter;

    @ApiModelProperty("编码规则预览值")
    private String codePreview;

    @ApiModelProperty("备注")
    private String remarks;
}
