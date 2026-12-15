package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 单据备注保存参数
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsOrderRemarkAddReq", description = "单据备注新增参数 VO")
public class WmsOrderRemarkAddReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -4650774529941027867L;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "备注订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;


    @ApiModelProperty(value = "备注传递订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    @NotEmpty
    private List<Integer> orderRemarkTypes;

    @ApiModelProperty(value = "备注内容")
    private String remark;

}


