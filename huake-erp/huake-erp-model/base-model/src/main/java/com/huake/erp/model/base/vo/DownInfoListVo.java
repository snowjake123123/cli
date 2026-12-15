package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 国家信息返回英文名称
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("id与对应参数value 格式的返回参数")
public class DownInfoListVo extends DownListVo {

    @Serial
    private static final long serialVersionUID = 1230696515934975226L;

    @ApiModelProperty("对应国家英文名称")
    private String enName;

}
