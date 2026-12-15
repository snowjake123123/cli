package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 产品供货商关联表--筛选条件
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@NoArgsConstructor
@ApiModel(value = "PdSupplierReqVo", description = "产品供货商关联表-筛选条件")
public class PdSupplierReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 4262653594211311062L;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("产品状态,0-上架,1-下架")
    private List<Integer> pdTypeList;
    /**
     * 构造器
     *
     * @param pdId 产品id
     */
    public PdSupplierReqVo(Long pdId) {
        this.pdId = pdId;
    }
}

