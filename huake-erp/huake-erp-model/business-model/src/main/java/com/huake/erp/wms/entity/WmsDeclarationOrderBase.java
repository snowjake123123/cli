package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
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
 * 报关单基础信息(WmsDeclarationOrderBase)实体类
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_declaration_order_base")
@ApiModel(value = "WmsDeclarationOrderBase", description = "报关单基础信息-实体类")
public class WmsDeclarationOrderBase implements Serializable {
    @Serial
    private static final long serialVersionUID = 4937167728655057272L;
    /**
     * 报关单id
     */
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("报关单id")
    private Long orderId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态 1 未完成  3已完成 ")
    private Integer billStatus;
    /**
     * 单据类型，自动获取当前单据名称
     */
    @ApiModelProperty("单据类型，自动获取当前单据名称")
    private String billType;
    /**
     * 报关类型 0 自主报关 1代理报关
     */
    @ApiModelProperty("报关类型 0 自主报关 1代理报关")
    private Integer declarationStatus;
    /**
     * 源报关单id
     */
    @ApiModelProperty("源报关单id")
    private Long sourceContractId;

    /**
     * 源报关合同编码
     */
    @ApiModelProperty("源报关合同编码")
    private String sourceContractCode;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户所在国家ID")
    private Long customerCountryId;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;
    /**
     * 海关备案号
     */
    @ApiModelProperty("海关备案号")
    private String customsRecordNumber;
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
     * 生产厂家
     */
    @ApiModelProperty("生产厂家")
    private String manufacturer;
    /**
     * 原产地
     */
    @ApiModelProperty("原产地")
    private String originPlace;

    @ApiModelProperty("结算方式")
    private String settlementMethodName;
    /**
     * 运输方式名称
     */
    @ApiModelProperty("运输方式名称")
    private String transportName;
    /**
     * 集装箱号
     */
    @ApiModelProperty("集装箱号")
    private String containerNumber;
    /**
     * 船名航次
     */
    @ApiModelProperty("船名航次")
    private String voyageNumber;
    /**
     * 航班号
     */
    @ApiModelProperty("航班号")
    private String flightNumber;
    /**
     * 提运单号
     */
    @ApiModelProperty("提运单号")
    private String waybillNumber;
    /**
     * 批准文号
     */
    @ApiModelProperty("批准文号")
    private String approvalNumber;
    /**
     * 许可证号
     */
    @ApiModelProperty("许可证号")
    private String licenseNumber;
    /**
     * 征免性质
     */
    @ApiModelProperty("征免性质")
    private String exemptionNature;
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
    /**
     * 装运港口
     */
    @ApiModelProperty("装运港口")
    private String shipmentPort;
    /**
     * 报关单页数
     */
    @ApiModelProperty("报关单页数")
    private Integer orderPages;

    @ApiModelProperty("包装种类")
    private String packagingType;

    @ApiModelProperty("件数")
    private String itemCount;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    @TableField(exist = false)
    private Integer templateType;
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

    @ApiModelProperty("统一社会信用代码")
    private String businessLicense;

    @ApiModelProperty("单证代码")
    private Integer documentCode;

    @ApiModelProperty("单证编号")
    private String documentNo;

    @ApiModelProperty("合同编码")
    private String contractNo;


    @ApiModelProperty("随附单证及编号")
    private String attachedDocuments;

    @ApiModelProperty("毛重")
    @NoFormatBigDecimal
    private BigDecimal billGrossWeight;

    @ApiModelProperty("净重")
    @NoFormatBigDecimal
    private BigDecimal billNetWeight;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
