package com.huake.erp.business.entity.sale.version;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-内销订单基础信息
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-内销订单基础信息")
@TableName("biz_domestic_order_base_version")
public class BizDomesticOrderBaseVersion extends BizDomesticOrderBase {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId("version_id")
    @ApiModelProperty(value = "版本ID(对应变更单ID)")
    private Long versionId;

    @ApiModelProperty(value = "主键id")
    private Long orderId;

}
