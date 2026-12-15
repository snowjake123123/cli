package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 产品图表数据
 */
@Getter
@Setter
@ApiModel("产品图表数据")
public class WmsInvWarningProductChartData implements Serializable {

    @Serial
    private static final long serialVersionUID = 5223294791430489186L;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品名称")
    private String pdCnName;
    /**
     * 产品类型 0:在售 1:下架 2:回收站
     */
    @ApiModelProperty(value = "产品类型 0:在售 1:下架 2:回收站")
    private Integer pdType;

    @ApiModelProperty("预警级别")
    private Integer warningLevel;

    @ApiModelProperty("预警级别描述")
    private String warningLevelDesc;

    @ApiModelProperty("仓库名称（预警规则中所选仓库，未选择则显示全部）")
    private String warehouseName;

    @ApiModelProperty("库存数量")
    private BigDecimal currentStock;

    @ApiModelProperty("超量预警库存数")
    private BigDecimal maxWarningStock;

    @ApiModelProperty("超量预警差异（超量预警库存数-当前产品在预警仓库下的库存数量差异）")
    private BigDecimal overstockDiff;

    @ApiModelProperty("不足预警库存数")
    private BigDecimal minWarningStock;

    @ApiModelProperty("不足预警差异（预警仓库下的库存数量-当前规则下不足预警库存数）")
    private BigDecimal shortageDiff;

    @ApiModelProperty(value = "差异绝对值", hidden = true)
    private BigDecimal diffAbs;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty("是否触发预警：true-是，false-否")
    private Boolean isTriggerWarning;
}
