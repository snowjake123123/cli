package com.huake.erp.wms.vo.resp.inv;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-04-27
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceTodoListVo", description = "子单数据")
public class WmsInvoiceTodoListVo implements Serializable {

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

    @ApiModelProperty(value = "单据状态 0-未完成 1-执行中 2-已完成")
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

    @ApiModelProperty("收款状态")
    private Integer collectionStatus;

    @ApiModelProperty("拣配状态")
    private Integer packingStatus;

    @ApiModelProperty("出运状态")
    private Integer shipmentStatus;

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

    @ApiModelProperty(value = "源单单号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "是否存在运输方案 true-存在 false-不存在")
    private Boolean transPlan = false;

    @ApiModelProperty(value = "是否工厂直发 true-是 false-否")
    private Boolean isFactoryDirect;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;
}
