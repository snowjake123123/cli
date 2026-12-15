package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizCost;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 历史版本-费用信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-费用信息实体类")
@TableName("biz_cost_version")
public class BizCostVersion extends BizCost {

    @Serial
    private static final long serialVersionUID = -5174829364718293641L;

    @ApiModelProperty("版本ID")
    private Long versionId;

}
