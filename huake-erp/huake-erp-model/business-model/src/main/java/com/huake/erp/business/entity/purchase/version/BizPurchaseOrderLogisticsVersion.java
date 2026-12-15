package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-采购订单相关物流信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-采购订单相关物流信息实体类")
@TableName("biz_purchase_order_logistics_version")
public class BizPurchaseOrderLogisticsVersion extends BizPurchaseOrderLogistics {

    @Serial
    private static final long serialVersionUID = -8630485463629897647L;

    @ApiModelProperty("版本ID")
    private Long versionId;

}
