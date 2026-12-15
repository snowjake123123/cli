package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 生产任务单产品信息修改实体类
 *
 * @author jiangzc
 * @since 2023-04-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("生产任务单产品信息修改实体类")
public class BizProductionOrderProductUpdateVo extends BizProductionOrderProduct {

    @Serial
    private static final long serialVersionUID = -7707486482569433278L;

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty("生产周期（天）")
    private String productionCycle;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty("物料成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal materialCost;

    @ApiModelProperty("费用成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal cost;

    @ApiModelProperty("入库成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal warehouseCost;

    @ApiModelProperty("标签")
    @TableField(exist = false)
    private List<BizLabelRelation> labels = new ArrayList<>();
}
