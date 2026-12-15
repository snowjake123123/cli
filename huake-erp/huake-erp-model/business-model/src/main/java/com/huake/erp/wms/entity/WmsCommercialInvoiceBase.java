package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 商业发票基础信息表(WmsCommercialInvoiceBase)实体类
 *
 * @author jiangzc
 * @since 2023-05-31
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_commercial_invoice_base")
@ApiModel(value = "WmsCommercialInvoiceBase", description = "商业发票基础信息表-实体类")
public class WmsCommercialInvoiceBase implements Serializable {
    @Serial
    private static final long serialVersionUID = -74393206192496481L;

    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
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

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户所在国家")
    private String customerCountryName;

    @ApiModelProperty("源报关合同日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceContractDate;

    @ApiModelProperty("发票号码")
    private String invoiceNumber;

    @ApiModelProperty("发票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("销售公司")
    private String orgName;

    @ApiModelProperty("结算方式")
    private String settlementMethodName;

    @ApiModelProperty("信用证号")
    private String creditCode;

    @ApiModelProperty("运输方式名称")
    private String transportName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("订单总金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("打印状态")
    private Integer printStatus;

    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    private Long createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新时间")
    private Long updateTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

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

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    @TableField(exist = false)
    private Integer templateType;
    
    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
