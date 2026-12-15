package com.huake.erp.business.vo.resp.supply;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 供货计划单产品spu信息
 *
 * @author jiangzc
 * @since 2024-09-05
 */
@Getter
@Setter
public class BizSupplyPlanProductHistoryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -181473257700888281L;

    @ApiModelProperty("主键id")
    private Long productId;

    @ApiModelProperty("SPU快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty("供货计划单id")
    private Long supplyPlanId;

    @ApiModelProperty("产品spuId")
    private Long pdId;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("产品英文规格")
    private String specsEnName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("产品sku信息")
    private List<BizSupplyPlanProductSkuHistoryVo> skuList;
}
