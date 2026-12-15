package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-03-06
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单新增产品信息实体类")
public class BizDomesticOrderProductAdd extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -766977690823015613L;

    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 单价
     */
    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;
    /**
     * 数量
     */
    @ApiModelProperty(value = "数量")
    private BigDecimal count;

    @ApiModelProperty(name = "金额")
    private BigDecimal orderAmount;
    /**
     * 溢短比例
     */
    @ApiModelProperty(value = "溢短比例")
    private Integer overShortRatio;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;
    /**
     * 入库数量
     */
    @ApiModelProperty(value = "入库数量")
    @TableField("receipt_quantity")
    private BigDecimal receiptQuantity;

    /**
     * 标品出库数量
     */
    @ApiModelProperty(name = "标品出库数量")
    private BigDecimal normalOutboundQuantity;

    /**
     * 赠品出库数量
     */
    @ApiModelProperty(name = "赠品出库数量")
    private BigDecimal giveawayOutboundQuantity;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * 报价单id
     */
    @ApiModelProperty(value = "报价单id")
    private Long quotationId;

    /**
     * 报价单编号
     */
    @ApiModelProperty(value = "报价单编号")
    private String quotationCode;

    /**
     * 新续类型(1：新客新签  2：老客新签  3.老客复购)
     */
    @ApiModelProperty(name = "新续类型", notes = "新续类型(1：新客新签  2：老客新签  3.老客复购)")
    private Integer continuationType;

    /**
     * 产品类型
     *
     * @see SalesOrderProductTypeEnum
     */
    @ApiModelProperty("产品类型：0-标准品、1-赠品")
    private Integer productType;

    @ApiModelProperty("产品包装快照id")
    private Long packageSnapshotId;

    @ApiModelProperty("产品包装id")
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "净重")
    private BigDecimal netWeight;

    @ApiModelProperty(value = "净重单位")
    private String netWeightUnit;

    @ApiModelProperty(value = "毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty(value = "毛重单位")
    private String grossWeightUnit;

    @ApiModelProperty(value = "包装净重")
    private BigDecimal packageNetWeight;

    @ApiModelProperty(value = "包装净重单位")
    private String packageNetWeightUnit;

    @ApiModelProperty(value = "包装毛重")
    private BigDecimal packageGrossWeight;

    @ApiModelProperty("历史产品快照id")
    private Long historySpuSnapshotId;


    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "长")
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    private BigDecimal volume;

    @ApiModelProperty(value = "长度单位")
    private String lengthUnitName;

    @ApiModelProperty(value = "体积单位")
    private String volumeUnitName;

}
