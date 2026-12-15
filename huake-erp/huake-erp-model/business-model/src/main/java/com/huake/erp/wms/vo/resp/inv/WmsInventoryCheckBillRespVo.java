package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存盘点单详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-05
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点单详情响应实体类")
public class WmsInventoryCheckBillRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3114754481709800464L;
    /**
     * 库存盘点单基础信息
     */
    @ApiModelProperty("库存盘点单基础信息")
    private WmsInventoryCheckBillBase checkBillBase;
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
