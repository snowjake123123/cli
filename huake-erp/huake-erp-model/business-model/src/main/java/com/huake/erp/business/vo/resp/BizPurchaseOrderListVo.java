package com.huake.erp.business.vo.resp;

import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("列表响应实体类")
public class BizPurchaseOrderListVo extends BizPurchaseOrderPageVo {
    @Serial
    private static final long serialVersionUID = 8346286730631294856L;

    @ApiModelProperty("子单")
    private List<BizPurchaseOrderPageVo> subOrderList;

    @ApiModelProperty("供货商分管人")
    private String chargeUsers;

    @ApiModelProperty("协作人")
    private String cooperationName;

    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();

    @ApiModelProperty(value = "待审核人")
    private String todoUser;
}
