package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 销售报价单订单协作人变更入参
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-13
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel("销售报价单订单协作人变更入参")
public class BizSaleQuotationCoordinatorReqVo extends BizCoordinatorReqVo {

    @ApiModelProperty("销售报价单查询列表参数实体类")
    private BizSaleQuotationSheetReqVo reqVo;

}
