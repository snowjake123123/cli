package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 生成商业发票入参对象
 *
 * @author jiangzc
 * @since 2023-05-31
 */

@Getter
@Setter
@ToString
@ApiModel("生成商业发票入参对象")
public class WmsCommercialInvoiceGenerateVo {

    @ApiModelProperty("单据类型，自动获取当前单据名称")
    private String billType;

    /**
     * 源报关合同id
     */
    @ApiModelProperty("源报关合同id")
    private Long sourceContractId;
    /**
     * 源报关合同编号
     */
    @ApiModelProperty("源报关合同编号")
    private String sourceContractCode;
    /**
     * 源报关合同日期
     */
    @ApiModelProperty("源报关合同日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceContractDate;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;

    /**
     * 销售公司
     */
    @ApiModelProperty("销售公司")
    private String orgName;
    /**
     * 结算方式
     */
    @ApiModelProperty("结算方式")
    private String settlementMethodName;
    /**
     * 信用证号
     */
    @ApiModelProperty("信用证号")
    private String creditCode;
    /**
     * 运输方式名称
     */
    @ApiModelProperty("运输方式名称")
    private String transportName;

    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;

    /**
     * 订单总金额
     */
    @ApiModelProperty("订单总金额")
    private Double totalOrderAmount;

    @ApiModelProperty("客户地址")
    private String customerAddress;

    @ApiModelProperty("目的港口")
    private String destinationPort;

    @ApiModelProperty("装运港口")
    private String shipmentPort;

    @ApiModelProperty("贸易术语")
    private Integer tradeTerm;

    @ApiModelProperty("合同编号")
    private String contractNo;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
