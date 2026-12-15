package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 售后服务产品信息表(BizAfterSalesOrderProduct)表实体类
 *
 * @author jiangzc
 * @since 2024-12-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_after_sales_order_product")
@ApiModel(value = "BizAfterSalesOrderProduct", description = "售后服务单据-产品信息表")
public class BizAfterSalesOrderProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -20738319567204243L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "销售订单id")
    private Long sourceBillId;

    @ApiModelProperty(value = "销售订单类型")
    private Long sourceBillType;

    @ApiModelProperty(value = "销售订单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceBillDate;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "出运数量")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty("退货数量")
    private BigDecimal returnQuantity;

    @ApiModelProperty("补发数量")
    private BigDecimal reissueQuantity;

    @ApiModelProperty(value = "售后类型 - 基础资料ID")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后类型")
    private String afterSalesType;

    @ApiModelProperty(value = "售后类型唯一标识: 见BizAfterSaleTypeEnum")
    private String afterSalesCode;

    @ApiModelProperty(value = "售后原因 - 基础资料ID")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @ApiModelProperty(value = "备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}

