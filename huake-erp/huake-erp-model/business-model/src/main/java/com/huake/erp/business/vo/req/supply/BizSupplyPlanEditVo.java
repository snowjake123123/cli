package com.huake.erp.business.vo.req.supply;

import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 供货计划单修改参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-05
 */
@Getter
@Setter
@ToString
@ApiModel("供货计划单修改参数")
public class BizSupplyPlanEditVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7320836827767308759L;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty(hidden = true)
    private String signPlace;

    @Valid
    @ApiModelProperty("供货计划产品信息")
    private List<BizSupplyPlanProduct> supplyPlanProducts;

}
