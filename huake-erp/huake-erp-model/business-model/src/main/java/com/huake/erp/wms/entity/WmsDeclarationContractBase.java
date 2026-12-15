package com.huake.erp.wms.entity;


import com.alibaba.fastjson2.annotation.JSONField;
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
 * 报关合同基础信息表(WmsDeclarationContractBase)实体类
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_declaration_contract_base")
@ApiModel(value = "WmsDeclarationContractBase", description = "报关合同基础信息表-实体类")
public class WmsDeclarationContractBase implements Serializable {
    @Serial
    private static final long serialVersionUID = -92840658627691814L;
    /**
     * 合同id
     */
    @TableId(value = "contract_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("合同id")
    private Long contractId;

    @TableField("contract_no")
    @ApiModelProperty("合同编号")
    private String contractNo;
    /**
     * 单据编号0
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date billDate;
    /**
     * 单据状态 1-未完成 3-已完成
     */
    @ApiModelProperty("单据状态 1-未完成 3-已完成")
    private Integer billStatus;
    /**
     * 客户Id
     */
    @ApiModelProperty("客户Id")
    private Long customerId;
    /**
     * 客户原始id
     */
    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户地址")
    private String customerAddress;

    @ApiModelProperty("客户国家ID")
    private Long customerCountryId;
    /**
     * 客户国家名称
     */
    @ApiModelProperty("客户国家名称")
    private String customerCountryName;
    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private String contactName;
    /**
     * 联系电话
     */
    @ApiModelProperty("联系电话")
    private String contactPhone;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyId;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyName;
    /**
     * 销售公司
     */
    @ApiModelProperty("销售公司")
    private String orgName;
    /**
     * 订单有效期
     */
    @ApiModelProperty("订单有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderValidityPeriod;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date deliveryDate;
    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人")
    private String sourceCreateName;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("选中的销售订单类型")
    private Integer selectedSaleType;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;
    /**
     * 目的国
     */
    @ApiModelProperty("目的国")
    private String destinationCountry;
    /**
     * 目的港口
     */
    @ApiModelProperty("目的港口")
    private String destinationPort;

    @ApiModelProperty("目的港口ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationPortId;
    /**
     * 装运港口id
     */
    @ApiModelProperty("装运港口id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long shipmentPortId;
    /**
     * 装运港口
     */
    @ApiModelProperty("装运港口")
    private String shipmentPort;
    /**
     * 运输方式id
     */
    @ApiModelProperty("运输方式id")
    private Long transportId;
    /**
     * 运输方式名称
     */
    @ApiModelProperty("运输方式名称")
    private String transportName;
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
     * 原产地
     */
    @ApiModelProperty("原产地")
    private String originPlace;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;
    /**
     * 打印模板
     */
    @ApiModelProperty(value = "打印模板")
    private Long printTemplate;
    /**
     * 打印模板名称
     */
    @ApiModelProperty(value = "打印模板名称")
    private String templateName;
    /**
     * 打印状态
     */
    @ApiModelProperty("打印状态")
    private Integer printStatus;
    /**
     * 打印次数
     */
    @ApiModelProperty("打印次数")
    private Integer printTimes;
    /**
     * 制单状态
     */
    @ApiModelProperty("制单状态 0 未制单  1 已制单")
    private Integer documentStatus;

    /**
     * 是否报关 0 否 1 是
     */
    @ApiModelProperty(value = "是否报关 0 否 1 是")
    @TableField(value = "is_declare_customs")
    private Boolean declareCustoms;

    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;
    /**
     * 创建人id
     */
    @ApiModelProperty("创建人id")
    private Long createBy;
    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Long createTime;
    /**
     * 更新人
     */
    @ApiModelProperty("更新人")
    private Long updateBy;
    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private Long updateTime;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    @TableField(exist = false)
    private Integer templateType;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
