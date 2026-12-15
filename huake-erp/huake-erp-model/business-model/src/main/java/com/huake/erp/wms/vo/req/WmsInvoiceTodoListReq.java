package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 出运计划单未完成列表查询
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceTodoListReq", description = "出运计划单未完成查询入参 VO")
public class WmsInvoiceTodoListReq extends WmsInvoiceDoneListReq {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中")
    private List<Integer> billStatusList;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStateList;

    @ApiModelProperty("收款状态")
    private List<Integer> collectionStatusList;

    @ApiModelProperty("拣配状态")
    private List<Integer> packingStatusList;

    @ApiModelProperty("出运状态")
    private List<Integer> shipmentStatusList;

    @ApiModelProperty(value = "源单类型")
    private List<Integer> saleTypeList;

}


