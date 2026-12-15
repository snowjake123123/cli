package com.huake.erp.business.entity.sale.version;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizExportOrderBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-出口订单基础信息
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_export_order_base_version")
@ApiModel(value = "BizExportOrderBaseVersion", description = "历史版本-出口订单基础信息")
public class BizExportOrderBaseVersion extends BizExportOrderBase {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "version_id", type = IdType.ASSIGN_ID)
    private Long versionId;

    @ApiModelProperty(value = "主键id")
    private Long id;

}
