package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-采购订单相关付款计划信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-采购订单相关付款计划信息实体类")
@TableName("biz_purchase_order_payment_version")
public class BizPurchaseOrderPaymentVersion extends BizPurchaseOrderPayment {

    @Serial
    private static final long serialVersionUID = 8317597618505665634L;

    @ApiModelProperty("版本ID")
    private Long versionId;

}
