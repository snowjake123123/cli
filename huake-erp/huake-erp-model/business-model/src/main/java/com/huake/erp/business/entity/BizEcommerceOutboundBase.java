package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 电商出库单主表
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("biz_ecommerce_outbound_base")
@ApiModel(value = "BizEcommerceOutboundBase对象", description = "电商出库单主表")
public class BizEcommerceOutboundBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "bill_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("流程模型id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long instanceId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("制单人")
    @TableField(value = "prepared_by")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    @TableField(value = "prepared_name")
    private String preparedName;

    @ApiModelProperty("源制单人")
    @TableField(value = "source_prepared_by")
    private Long sourcePreparedBy;

    @ApiModelProperty("源制单人名称")
    @TableField(value = "source_prepared_name")
    private String sourcePreparedName;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("联系人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerUserId;

    @ApiModelProperty("联系人")
    private String customerUser;

    @ApiModelProperty("联系电话")
    private String customerNumber;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;

    @ApiModelProperty("备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @ApiModelProperty("地址标签id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long addressLabelId;

    @ApiModelProperty("地址标签")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String addressLabel;

    @ApiModelProperty("物流国家id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long countryId;

    @ApiModelProperty("物流国家")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String countryName;

    @ApiModelProperty("物流省/州id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long provinceId;

    @ApiModelProperty("物流省/州")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String provinceName;

    @ApiModelProperty("物流城市id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cityId;

    @ApiModelProperty("物流城市")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String cityName;

    @ApiModelProperty("物流详细地址")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String detailAddress;

    @ApiModelProperty("组织id")
    private Long orgId;
}
