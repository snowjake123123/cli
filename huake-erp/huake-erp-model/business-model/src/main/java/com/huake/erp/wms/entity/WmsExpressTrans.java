package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 快递运输表(WmsExpressTrans)实体类
 *
 * @author sunxk
 * @since 2023-05-30
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_express_trans")
@ApiModel(value = "WmsExpressTrans", description = "快递运输表")
public class WmsExpressTrans extends BaseModel {

    @Serial
    private static final long serialVersionUID = -11153990183795880L;


    @ApiModelProperty("运输单id")
    @TableId
    private Long transId;

    @ApiModelProperty("运输单编号")
    private String transCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date transDate;

    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer transStatus;

    @ApiModelProperty("总费用")
    private BigDecimal totalCost;

    @ApiModelProperty(value = "本位币结算金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("结算类型id")
    private Long settlementMethodId;

    @ApiModelProperty("结算类型名称")
    private String settlementMethodName;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("承运商名称")
    @TableField(exist = false)
    private String carrierName;

    @ApiModelProperty("物流单号")
    @TableField(exist = false)
    private String logisticsNo;

    @ApiModelProperty("快递信息")
    @TableField(exist = false)
    private List<WmsExpress> expressList;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty("单据传递备注信息")
    @TableField(exist = false)
    private List<WmsOrderRemark> wmsOrderRemark;

}

