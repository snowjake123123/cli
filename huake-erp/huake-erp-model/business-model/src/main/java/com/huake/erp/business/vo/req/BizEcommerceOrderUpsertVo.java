package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.model.base.model.ValidModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 电商订单新增/修改入参
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单新增/修改入参")
public class BizEcommerceOrderUpsertVo extends ValidModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否暂存")
    private Boolean isTemp = Boolean.TRUE;

    @Valid
    @ApiModelProperty("基础信息")
    private BizEcommerceOrderBase orderBase;

    @Valid
    @ApiModelProperty("产品信息")
    private List<BizEcommerceOrderProduct> orderProducts;


}
