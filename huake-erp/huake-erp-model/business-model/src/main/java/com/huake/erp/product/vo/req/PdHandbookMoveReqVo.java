package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 移动手册请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-14
 */
@Getter
@Setter
@ToString
@ApiModel("移动手册请求参数实体类")
public class PdHandbookMoveReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6439025480289424954L;

    @NotNull(message = "{NotNull.PdHandbookMoveReqVo.categoryId}")
    @ApiModelProperty("分类id")
    private Long categoryId;

    @NotEmpty(message = "{NotEmpty.PdHandbookMoveReqVo.ids}")
    @ApiModelProperty("手册id集合")
    private List<Long> ids;

}
