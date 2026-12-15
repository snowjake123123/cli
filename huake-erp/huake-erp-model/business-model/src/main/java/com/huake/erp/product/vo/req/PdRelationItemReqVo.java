package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 修改图片名称
 *
 * @author heyangyang
 * @since 2024-04-01
 */
@Getter
@Setter
@ToString
public class PdRelationItemReqVo implements Serializable {

    @ApiModelProperty("产品id")
    @NotNull(message = "{NotNull.PdRelationItemReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty("产品图片id")
    @NotNull(message = "{NotNull.PdRelationItemReqVo.itemId}")
    private Long itemId;

    @ApiModelProperty("图片名称")
    @NotBlank(message = "{NotBlank.PdRelationItemReqVo.fileName}")
    private String fileName;

}
