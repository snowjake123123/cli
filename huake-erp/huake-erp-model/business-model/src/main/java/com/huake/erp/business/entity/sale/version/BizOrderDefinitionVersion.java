package com.huake.erp.business.entity.sale.version;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizOrderDefinition;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-出口订单销售订单译文信息
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_order_definition_version")
@ApiModel(value = "BizOrderDefinitionVersion", description = "历史版本-出口订单销售订单译文信息")
public class BizOrderDefinitionVersion extends BizOrderDefinition {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableField("version_id")
    @ApiModelProperty(value = "版本id")
    private Long versionId;

}
