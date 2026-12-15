package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 电商订单协作人批量调整入参
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizEcommerceOrderCoordinatorReqVo", description = "电商订单协作人批量调整入参")
public class BizEcommerceOrderCoordinatorReqVo extends BizCoordinatorReqVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("批量修改范围查询参数")
    private BizEcommerceOrderPageReqVo reqVo;
}
