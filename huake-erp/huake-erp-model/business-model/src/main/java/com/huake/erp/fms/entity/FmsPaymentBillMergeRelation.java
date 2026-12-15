package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 付款单合并付款源单关联表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("付款单合并付款源单关联表")
@TableName("fms_payment_bill_merge_relation")
public class FmsPaymentBillMergeRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 3250509309290366186L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 源付款单id
     */
    @TableField("source_bill_id")
    @ApiModelProperty("源付款单id")
    private Long sourceBillId;
    /**
     * 合并后付款单id
     */
    @TableField("merge_bill_id")
    @ApiModelProperty("合并后付款单id")
    private Long mergeBillId;

}
