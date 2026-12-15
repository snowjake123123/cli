package com.huake.erp.wms.vo.resp.declaration;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 报关单分页查询反参
 *
 * @author jiangzc
 * @since 2023-05-30
 */

@Setter
@Getter
@ToString
@ApiModel("报关单分页查询反参")
public class WmsDeclarationOrderPageVo {

    @ApiModelProperty("id")
    private Long orderId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据类型")
    private String billType;

    @ApiModelProperty("单据状态 1 未完成  3已完成 ")
    private Integer billStatus;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家")
    private String customerCountryName;

    @ApiModelProperty("结汇方式")
    private String settlementMethodName;

    @ApiModelProperty("贸易术语")
    private String tradeTerm;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("合同id")
    private Long sourceContractId;

    @ApiModelProperty("源合同编号")
    private String sourceContractCode;

    @ApiModelProperty("合同编号")
    private String contractNo;

    @ApiModelProperty("打印状态")
    private Integer printStatus;

    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("打印模板id")
    private Long printTemplate;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    private Integer templateType;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
