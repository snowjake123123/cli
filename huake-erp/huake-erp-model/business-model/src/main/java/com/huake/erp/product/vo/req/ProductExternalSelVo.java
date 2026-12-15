package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 添加供货商获取产品及供货商信息查询条件
 *
 * @author heyangyang
 * @since 2023-02-13
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductExternalSelVo", description = "添加供货商获取产品及供货商信息查询条件")
public class ProductExternalSelVo extends PageVO {

    private static final long serialVersionUID = 7215543633113379658L;

    /**
     * 产品属性 在售/下架/回收站
     */
    @ApiModelProperty(value = "产品类型 0:在售 1:下架 2:回收站", hidden = true)
    private List<Integer> pdTypes;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id", hidden = true)
    private Long orgId;

}
