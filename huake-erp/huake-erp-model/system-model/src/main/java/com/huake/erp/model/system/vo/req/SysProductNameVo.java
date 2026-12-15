package com.huake.erp.model.system.vo.req;


import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 产品名称
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysProductNameVo", description = "产品名称")
public class SysProductNameVo {
    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id,新增不填")
    @NotNull(message = "{NotNull.SysProductNameVo.productNameId}", groups = {UpdateGroup.class})
    private Long productNameId;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    @Size(message = "{Size.SysProductNameVo.productName}", max = 100)
    @NotBlank(message = "{NotBlank.SysProductNameVo.productName}")
    private String productName;
}

