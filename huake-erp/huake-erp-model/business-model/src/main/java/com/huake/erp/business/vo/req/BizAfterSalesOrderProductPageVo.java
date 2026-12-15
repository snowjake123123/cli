package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;

/**
 * 售后服务单-产品-分页查询条件
 *
 * @author lw
 * @since 2025-05-26
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizAfterSalesSelectProductReq", description = "售后服务单-选择产品-查询条件")
public class BizAfterSalesOrderProductPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 754354992721247745L;



    @ApiModelProperty(value = "售后服务订单ID")
    private Long billId;

}
