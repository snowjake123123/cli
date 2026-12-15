package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出运计划单详情
 *
 * @author wangkai
 * @since 2023-04-27
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceDetailResp", description = "详情")
public class WmsInvoiceDetailResp extends PrintModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "基本信息")
    private WmsInvoiceDetailBaseResp base;

    @ApiModelProperty(value = "产品信息")
    private List<WmsInvoiceProduct> pdList;

    /**
     * 运输方案
     */
    @ApiModelProperty(value = "运输方案卡片")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty(value = "唛头信息")
    private List<BizExportMarkVo> markList;

    @ApiModelProperty(value = "运输方案选择")
    private List<BizOrderTransPlanCard> transPlanCardSelections;
}
