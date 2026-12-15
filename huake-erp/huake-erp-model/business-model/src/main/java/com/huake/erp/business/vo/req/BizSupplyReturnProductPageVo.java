package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;

/**
 * 退货单-产品-分页查询条件
 *
 * @author lw
 * @since 2025-05-26
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizAfterSalesSelectProductReq", description = "退货单-选择产品-查询条件")
public class BizSupplyReturnProductPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -1227009120198141985L;


    @ApiModelProperty(value = "退货单ID")
    private Long billId;

}
