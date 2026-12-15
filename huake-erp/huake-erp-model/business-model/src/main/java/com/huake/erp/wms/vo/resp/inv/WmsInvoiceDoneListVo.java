package com.huake.erp.wms.vo.resp.inv;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-04-27
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceDoneListVo", description = "已完成列表数据")
public class WmsInvoiceDoneListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6839224255623332062L;

    @ApiModelProperty(value = "id")
    private Long invoiceId;

    @ApiModelProperty(value = "母单ID")
    private Long parentId;

    @ApiModelProperty(value = "发货单类型 0-普通单 1-合并单")
    private Integer invoiceType;

    @ApiModelProperty(value = "单据日期")
    private Long billDate;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "交货日期")
    private Long deliveryDate;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty(value = "源单类型")
    private Integer saleType;

    @ApiModelProperty(value = "源单类型名称")
    private String saleTypeName;

    @ApiModelProperty(value = "源单编号")
    private String saleCode;

    @ApiModelProperty(value = "赠品单主单类型")
    private Integer giveSaleType;

    @ApiModelProperty(value = "赠品单主单编号")
    private String giveSaleCode;

    @ApiModelProperty(value = "赠品单主单类型名称")
    private String giveSaleTypeName;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty(value = "子单")
    private List<WmsInvoiceDoneListVo> children;
}
