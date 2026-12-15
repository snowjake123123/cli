package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Collection;

/**
 * 其他出入库选产品列表请求入参
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "其他出入库选产品列表请求入参", value = "PdReqVo")
@EqualsAndHashCode(callSuper = true)
public class PdReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 925192138077319208L;
    /**
     * 仓库ID
     */
    @ApiModelProperty(value = "仓库ID")
    private Long warehouseId;
    /**
     * 分类ID
     */
    @ApiModelProperty(value = "分类ID")
    private Long categoryId;
    /**
     * pdIds
     */
    @ApiModelProperty(hidden = true)
    private Collection<Long> pdIds;
    /**
     * skuPdIds
     */
    @ApiModelProperty(hidden = true)
    private Collection<Long> skuPdIds;
}
