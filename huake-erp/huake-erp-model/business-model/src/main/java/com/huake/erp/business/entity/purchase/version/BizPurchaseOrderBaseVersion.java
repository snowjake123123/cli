package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-采购订单基础信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-采购订单基础信息实体类")
@TableName("biz_purchase_order_base_version")
public class BizPurchaseOrderBaseVersion extends BizPurchaseOrderBase {

    @Serial
    private static final long serialVersionUID = -8076408456866875454L;

    @TableId(value = "version_id", type = IdType.ASSIGN_ID)
    private Long versionId;

    // 因为父类 orderId 是主键 所以这里显示声明order_id为普通字段
    @TableField("order_id")
    private Long orderId;

}
