package com.huake.erp.business.vo.req.supply;

import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-05
 */
@Getter
@Setter
@ToString
@ApiModel("供货计划单信息")
public class BizSupplyPlanVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6280366974175757608L;

    @ApiModelProperty("供货计划基本信息")
    private BizSupplyPlanBase supplyPlanBase;

    @ApiModelProperty("供货计划产品信息")
    private List<BizSupplyPlanProduct> supplyPlanProducts;

}
