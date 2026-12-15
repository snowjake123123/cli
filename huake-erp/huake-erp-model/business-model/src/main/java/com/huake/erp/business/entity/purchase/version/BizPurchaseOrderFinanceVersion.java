package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-采购订单相关财务信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-采购订单相关财务信息实体类")
@TableName("biz_purchase_order_finance_version")
public class BizPurchaseOrderFinanceVersion extends BizPurchaseOrderFinance {

    @Serial
    private static final long serialVersionUID = -7066422084970913551L;

    @ApiModelProperty("版本ID")
    private Long versionId;

}
