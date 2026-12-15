package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 拣配包装单和产品的关联表(WmsPackingProduct)实体类
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_packing_product")
@ApiModel(value = "WmsPackingProduct", description = "拣配包装单和产品的关联表-实体类")
public class WmsPackingProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = 430438425392429532L;
    /**
     * 主键id
     */
    @TableId(value = "packing_product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long packingProductId;
    /**
     * 包装单id
     */
    @ApiModelProperty("包装单id")
    private Long packingId;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty("产品包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty("产品包装单位")
    @TableField(exist = false)
    private String packageUnit;

    @ApiModelProperty(name = "产品spu快照id")
    private Long spuSnapshotId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    @TableField(exist = false)
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    @TableField(exist = false)
    private String pdCode;
    /**
     * 产品缩略图
     */
    @ApiModelProperty("产品缩略图")
    @TableField(exist = false)
    private String pdMainPath;
    /**
     * 产品中文名称
     */
    @ApiModelProperty(name = "产品中文名称")
    @TableField(exist = false)
    private String pdCnName;
    /**
     * 产品英文名称
     */
    @ApiModelProperty(name = "产品英文名称")
    @TableField(exist = false)
    private String pdEnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty(name = "产品中文型号")
    @TableField(exist = false)
    private String pdCnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    @TableField(exist = false)
    private String pdEnModel;

    /**
     * 中文规格
     */
    @ApiModelProperty(name = "中文规格")
    @TableField(exist = false)
    private String specsCnName;
    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    @TableField(exist = false)
    private String specsEnName;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 发货数量
     */
    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;
    /**
     * 工厂直发数量
     */
    @ApiModelProperty("工厂直发数量")
    private BigDecimal directDeliveryNum;

    /**
     * 非工厂直发数量
     */
    @ApiModelProperty("非工厂直发数量")
    private BigDecimal nonDirectDeliveryNum;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;
    /**
     * 包装数量
     */
    @ApiModelProperty("包装数量")
    private BigDecimal packingNum;
    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long saleOrderId;
    /**
     * 销售订单单号
     */
    @ApiModelProperty("销售订单单号")
    private String saleOrderCode;
    /**
     * 销售订单单号
     */
    @ApiModelProperty("销售订单单号")
    private Integer saleOrderType;

    @ApiModelProperty("销售订单制单人")
    private Long salePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;
    /**
     * 打包状态 已打包、部分打包 、未打包
     */
    @ApiModelProperty("打包状态 0 未打包、1 部分打包、2 已打包")
    private Integer packingStatus;
    /**
     * 抽检比例
     */
    @ApiModelProperty("出库检验方式  0 全检 1 抽检 2-免检")
    private Integer outWarehouseType;
    /**
     * 抽检比例
     */
    @ApiModelProperty("抽检比例")
    private BigDecimal proportion;
    /**
     * 租户号
     */
    @ApiModelProperty("租户号")
    private Long tenantId;

}
