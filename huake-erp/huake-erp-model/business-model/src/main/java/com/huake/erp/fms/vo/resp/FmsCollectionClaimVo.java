package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsCollectionClaim;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 收款单信息
 *
 * @author heyangyang
 * @since 2024-11-15
 */
@Getter
@Setter
public class FmsCollectionClaimVo extends FmsCollectionClaim {

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

}
