package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 商业发票分页查询反参
 *
 * @author jiangzc
 * @since 2023-06-01
 */

@Setter
@Getter
@ToString
@ApiModel("商业发票分页查询反参")
public class WmsCommercialInvoicePageVo {


    @ApiModelProperty("发票id")
    private Long invoiceId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据类型")
    private String billType;

    @ApiModelProperty("单据状态 1-未完成 3-已完成")
    private Integer billStatus;

    @ApiModelProperty("源报关合同id")
    private Long sourceContractId;

    @ApiModelProperty("源报关合同编号")
    private String sourceContractCode;

    @ApiModelProperty("源报关合同日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceContractDate;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户所在国家")
    private String customerCountryName;

    @ApiModelProperty("发票号码")
    private String invoiceNumber;

    @ApiModelProperty("发票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("订单总金额")
    private Double totalOrderAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("打印状态")
    private Integer printStatus;

    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("合同编号")
    private String contractNo;

    @ApiModelProperty("打印模板id")
    private Long printTemplate;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    private Integer templateType;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
