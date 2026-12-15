package com.huake.erp.wms.vo.resp.declaration;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 报关合同分页查询反参
 *
 * @author jiangzc
 * @since 2023-05-27
 */
@Setter
@Getter
@ToString
@ApiModel("报关合同分页查询反参")
public class WmsDeclarationContractPageVo implements Serializable {

    private static final long serialVersionUID = 2346254974865414572L;

    @ApiModelProperty("id")
    private Long contractId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据状态 1 未完成  3已完成 ")
    private Integer billStatus;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家")
    private String customerCountryName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private String sourceOrderType = "拣配包装单";

    @ApiModelProperty("打印状态")
    private Integer printStatus;

    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("制单状态")
    private Integer documentStatus;

    @ApiModelProperty("合同编码")
    private String contractNo;

    @ApiModelProperty("打印模板id")
    private Long printTemplate;

    @ApiModelProperty(value = "是否报关 0 否 1 是")
    @TableField(value = "is_declare_customs")
    private Boolean declareCustoms;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    private Integer templateType;
    
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
