package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;


/**
 * 产品海关信息
 *
 * @author xiaokang
 * @since 2024-12-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdHsInfoVo", description = "产品海关信息")
public class PdHsInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1525741020907393145L;

    @ApiModelProperty(value = "产品SPU-ID")
    private Long pdId;

    @ApiModelProperty("海关编码ID")
    private Long hsId;

    @ApiModelProperty("海关编码")
    private String hsCode;

    @ApiModelProperty("海关编码中文名称")
    private String hsCnName;

    @ApiModelProperty("海关编码状态 0-启用 1-过期")
    private Integer hsStatus;

}
