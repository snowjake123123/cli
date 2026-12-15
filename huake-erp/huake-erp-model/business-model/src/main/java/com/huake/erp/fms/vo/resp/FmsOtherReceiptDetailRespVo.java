package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-29
 */
@Getter
@Setter
@ApiModel(value = "FmsOtherReceiptDetailRespVo对象", description = "其他收款单详情")
public class FmsOtherReceiptDetailRespVo implements Serializable {

    @ApiModelProperty("其他收款单 基础信息")
    private FmsOtherReceiptBase base;

    @ApiModelProperty("其他收款单 收款明细")
    private List<FmsOtherReceiptParticulars> particularsList;
}
