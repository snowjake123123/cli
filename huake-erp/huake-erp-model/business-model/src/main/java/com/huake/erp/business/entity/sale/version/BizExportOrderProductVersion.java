package com.huake.erp.business.entity.sale.version;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizExportOrderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-出口订单产品信息
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_export_order_product_version")
@ApiModel(value = "BizExportOrderProductVersion", description = "历史版本-出口订单产品信息")
public class BizExportOrderProductVersion extends BizExportOrderProduct {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableField("version_id")
    @ApiModelProperty(value = "版本id")
    private Long versionId;

    @ApiModelProperty("出口订单产品行ID")
    private Long exportPdId;

}
