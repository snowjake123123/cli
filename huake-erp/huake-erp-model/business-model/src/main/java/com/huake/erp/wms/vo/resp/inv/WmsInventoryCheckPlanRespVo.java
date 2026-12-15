package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.wms.entity.WmsInventoryCheckPlanBase;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 库存盘点计划单信息详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点计划单信息详情响应实体类")
public class WmsInventoryCheckPlanRespVo implements Serializable {
    private static final long serialVersionUID = 1779690252965509664L;

    /**
     * 盘点计划单基础信息
     */
    @ApiModelProperty("盘点计划单基础信息")
    private WmsInventoryCheckPlanBase checkPlanBase;
    /**
     * 盘点人信息集合
     */
    @ApiModelProperty("盘点人信息集合")
    private List<WmsInventoryCheckerRelation> checkerInfos;
    /**
     * 产品信息集合
     */
    @ApiModelProperty("产品信息集合")
    private List<WmsInventoryCheckProduct> productInfos;


}
