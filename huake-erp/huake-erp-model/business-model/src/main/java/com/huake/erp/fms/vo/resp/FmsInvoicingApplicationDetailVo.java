package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsInvoicingApplication;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 开票申请详情
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@ApiModel(value = "开票申请详情")
public class FmsInvoicingApplicationDetailVo implements Serializable {

    /**
     * 开票基础信息
     */
    @ApiModelProperty(value = "开票基础信息")
    private FmsInvoicingApplication application;

    @ApiModelProperty(value = "源单卡片列表")
    private List<FmsInvoiceApplicationSourceCardDetailVo> sourceCardList;
}
