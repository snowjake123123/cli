package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.vo.req.ProductEditDataVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产品详情返回数据
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductInfoRespVo", description = "产品信息返回")
@NoArgsConstructor
public class ProductInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2300773101109663369L;


    /**
     * 产品修改数据Vo
     */
    @ApiModelProperty(value = "产品修改数据Vo")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.ProductInfoRespVo.productEditDataVo}")
    private ProductEditDataVo productEditDataVo;


    /**
     * 产品基本信息
     */
    @ApiModelProperty(value = "产品基础信息")
    private ProductInfoSpuRespVo base;

    /**
     * 产品明细
     */
    @ApiModelProperty(value = "产品明细")
    private ProductInfoDetailRespVo detail;

    /**
     * 产品库存及效期设置
     */
    @ApiModelProperty(value = "产品其他信息")
    private PdInfoInventoryRespVo inventory;


    /**
     * 缩略图
     */
    @ApiModelProperty(value = "缩略图")
    private String pdFilePath;

    @ApiModelProperty("采购订单相关附件")
    private List<BizFileResp> fileResps;

}
