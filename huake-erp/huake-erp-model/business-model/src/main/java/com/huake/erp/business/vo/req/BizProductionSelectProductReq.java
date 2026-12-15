package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生产退货单-选择产品-查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel(value = "BizProductionSelectProductReq", description = "生产退货单-选择产品-查询条件")
public class BizProductionSelectProductReq extends PageVO {
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "生产订单ID")
    private Long productionId;
}
