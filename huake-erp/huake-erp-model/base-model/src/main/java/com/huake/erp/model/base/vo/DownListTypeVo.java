package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-29
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("下拉值类型")
public class DownListTypeVo extends DownListVo {
    @Serial
    private static final long serialVersionUID = 4204789208439363030L;

    @ApiModelProperty("类型")
    private Integer type;

    @ApiModelProperty("是否为真")
    private Boolean isTrue;

}
