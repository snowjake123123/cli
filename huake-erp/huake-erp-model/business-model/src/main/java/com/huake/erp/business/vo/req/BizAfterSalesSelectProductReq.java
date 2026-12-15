package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 售后服务单-选择产品-查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizAfterSalesSelectProductReq", description = "售后服务单-选择产品-查询条件")
public class BizAfterSalesSelectProductReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "销售订单ID")
    @NotNull(message = "{NotNull.BizAfterSales.saleId}")
    private Long saleId;

    @ApiModelProperty(value = "销售订单类型")
    @NotNull(message = "{NotNull.BizAfterSales.saleType}")
    private Integer saleType;
}
