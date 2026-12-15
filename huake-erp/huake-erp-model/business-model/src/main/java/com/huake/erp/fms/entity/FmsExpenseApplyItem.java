package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * 费用报销申请单明细表(FmsExpenseApplyItem)实体类
 *
 * @author sunxk
 * @since 2023-06-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "fms_expense_apply_item")
@ApiModel(value = "FmsExpenseApplyItem", description = "费用报销申请单明细表")
public class FmsExpenseApplyItem extends BaseModel {

    @Serial
    private static final long serialVersionUID = -69067458665554607L;

    @ApiModelProperty("费用报销明细id")
    @TableId
    private Long itemId;

    @ApiModelProperty("费用报销单id")
    private Long applyId;

    @ApiModelProperty("源单类型：售后服务单、销售退货单、采购退货单、生产退货单、出口订单、内销订单、采购订单、无")
    private Integer sourceBillType;

    @ApiModelProperty("源单id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceBillCode;

    @ApiModelProperty("源制单人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long sourcePreparedBy;

    @ApiModelProperty("源制单人名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourcePreparedName;

    @ApiModelProperty("报销费用id")
    private Long costId;

    @ApiModelProperty("报销费用名称")
    private String costName;

    @ApiModelProperty("费用用途")
    private String costUseTo;

    @ApiModelProperty("报销费用")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "报销费用本位币结算金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @TableField("cancel_time")
    @ApiModelProperty("作废时间")
    private Date cancelTime;

    @ApiModelProperty(value = "订单冻结状态 0 未冻结1 已冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;

    @ApiModelProperty(value = "返回附件")
    @TableField(exist = false)
    private List<BizFileResp> fileResps;

    @ApiModelProperty("保存附件")
    @TableField(exist = false)
    private List<BizFileReq> fileReq;
    @TableField(exist = false)
    @ApiModelProperty("是否已红冲")
    private Boolean isRedFlush;

    /**
     * 实付款状态：0未付款，1已付款，2已扣除，3已红冲
     */
    @TableField("actual_payment_status")
    @ApiModelProperty("实付款状态：0未付款，1已付款，2已扣除，3已红冲")
    private Integer actualPaymentStatus;

}
