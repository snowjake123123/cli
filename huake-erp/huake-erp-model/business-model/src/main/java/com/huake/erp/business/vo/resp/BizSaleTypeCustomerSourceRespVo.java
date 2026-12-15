package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("客户来源饼图反参")
public class BizSaleTypeCustomerSourceRespVo implements Serializable {

    @ApiModelProperty("客户来源排行榜")
    private List<BizSaleTypeCustomerSourceVo> topTen;

    @ApiModelProperty("其他来源")
    private BizSaleTypeCustomerSourceVo other;
}
