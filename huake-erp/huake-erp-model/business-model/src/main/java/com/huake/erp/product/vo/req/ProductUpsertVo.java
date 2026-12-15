package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdPackage;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产品基础信息新增vo
 *
 * @author heyangyang
 * @since 2023-02-06
 */

@Setter
@Getter
@ToString
@ApiModel(value = "ProductBaseInsertVo", description = "产品基础信息新增vo")
public class ProductUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5578651566146935425L;

    /**
     * 产品基本信息
     */
    @ApiModelProperty(value = "产品基本信息")
    @NotNull(message = "{NotNull.ProductUpsertVo.base}")
    @Valid
    private ProductBaseUpsertVo base;

    /**
     * 产品详细信息
     */
    @ApiModelProperty(value = "产品详细信息")
    @NotNull(message = "{NotNull.ProductUpsertVo.detail}")
    @Valid
    private ProductDetailUpsertVo detail;

    /**
     * 供货商信息
     */
    @Valid
    private List<PdSkuUpsertVo> supplierList;

    /**
     * 指导价信息
     */
    @Valid
    private List<PdPriceSpuVo> priceList;

    /**
     * 库存信息 (产品页面其他信息)
     */
    @ApiModelProperty(value = "页面其他信息数据存储")
    @Valid
    private PdInfoInventoryUpsertVo inventory;

    /**
     * 包装信息
     */
    @ApiModelProperty(value = "包装信息")
    @Valid
    private List<PdPackage> packs;

    /**
     * 产品修改数据Vo
     */
    @ApiModelProperty(value = "产品修改数据Vo")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.ProductUpsertVo.productEditDataVo}")
    private ProductEditDataVo productEditDataVo;

    /**
     * 产品修改数据Vo
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty(value = "是否删除主图")
    private Boolean deleteMainPic;

    /**
     * 是否继续保存
     */
    private boolean forceSave;
}
