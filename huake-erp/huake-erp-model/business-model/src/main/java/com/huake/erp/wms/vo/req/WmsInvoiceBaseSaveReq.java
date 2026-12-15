package com.huake.erp.wms.vo.req;

import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 出运计划单保存参数
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceViewSaveReq", description = "出运计划单保存入参 VO")
public class WmsInvoiceBaseSaveReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;
    /**
     * 基本信息
     */
    @ApiModelProperty("基本信息")
    @NotNull(message = "{NotNull.WmsInvoiceSaveReq.base}")
    private WmsInvoiceBase base;
    /**
     * 运输方案
     */
    @ApiModelProperty(value = "运输方案卡片")
    @NotNull(message = "{NotNull.WmsInvoiceSaveReq.transPlanCard}", groups = {SubmitGroup.class})
    private BizOrderTransPlanCard transPlanCard;
}
