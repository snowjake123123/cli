package com.huake.erp.business.vo.resp.sale;

import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 内销订单变更单详情 响应VO
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单变更单详情 响应VO")
public class BizDomesticOrderChangeRespVo extends BizDomesticOrderDetailVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("销售变更单信息 (主表信息)")
    private BizSaleOrderBaseChangeVo orderChangeBase;

}
