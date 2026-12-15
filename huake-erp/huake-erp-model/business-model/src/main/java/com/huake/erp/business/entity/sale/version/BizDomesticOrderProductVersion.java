package com.huake.erp.business.entity.sale.version;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-内销订单产品信息
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-内销订单产品信息")
@TableName("biz_domestic_order_product_version")
public class BizDomesticOrderProductVersion extends BizDomesticOrderProduct {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableField("version_id")
    @ApiModelProperty(value = "版本ID(对应变更单ID)")
    private Long versionId;

    @ApiModelProperty("内销订单产品行ID")
    private Long domesticPdId;

}
