package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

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
@ApiModel(value = "WmsOrderRemarkEditReq", description = "单据备注保存参数 VO")
public class WmsOrderRemarkEditReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "id")
    private List<Long> ids;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "备注传递订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderRemarkType;

    @ApiModelProperty(value = "备注内容")
    private String remark;

    @ApiModelProperty(value = "备注传递是否提交(0:未提交 1:已提交)")
    private Integer remarkSubmit;

}


