package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-订单SKU产品快照实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-订单SKU产品快照实体类")
@TableName("biz_product_sku_snapshot_version")
public class BizProductSkuSnapshotVersion extends BizProductSkuSnapshot {

    @Serial
    private static final long serialVersionUID = -8462917350284619273L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("version_id")
    @ApiModelProperty("版本ID（变更单ID）")
    private Long versionId;

    // 因为父类 skuSnapshotId 是主键，所以这里显式声明为普通字段
    @TableField("sku_snapshot_id")
    private Long skuSnapshotId;

}
