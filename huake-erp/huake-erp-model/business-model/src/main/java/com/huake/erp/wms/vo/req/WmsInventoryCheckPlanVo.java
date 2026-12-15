package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存盘点计划基础信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点计划基础信息实体类")
public class WmsInventoryCheckPlanVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -9062966234740984137L;

    /**
     * 计划单基础信息
     */
    @Valid
    @ApiModelProperty("计划单基础信息")
    private WmsInventoryCheckPlanBaseVo planBaseInfo;
    /**
     * 盘点计划单盘点人信息集合
     */
    @Valid
    @ApiModelProperty("盘点人信息集合")
    @NotEmpty(message = "{NotEmpty.WmsInventoryCheckPlanVo.checkerInfos}")
    private List<WmsInventoryCheckerRelation> checkerInfos;
    /**
     * 新增盘点计划单产品信息集合
     */
    @ApiModelProperty("新增产品信息集合")
    private List<WmsInventoryCheckProduct> addProductInfos;
    /**
     * 删除盘点计划单产品信息集合
     */
    @ApiModelProperty("删除产品信息集合")
    private List<Long> delProductIds;

}
