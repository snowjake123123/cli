package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 入库提醒单产品信息实体类
 *
 * @author rex
 * @since 2025-04-09
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel("入库提醒单产品信息实体类")
@TableName("biz_inventory_reminder_product")
public class BizInventoryReminderProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -6070528795487416453L;

    @TableId(value = "receipt_product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id,新增忽略")
    private Long receiptProductId;

    @TableField("notice_id")
    @ApiModelProperty("入库提醒单订单id")
    private Long noticeId;

    @NotNull(message = "{NotNull.BizInventoryReminderProduct.purchaseNum}")
    @TableField("purchase_num")
    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty("未入库数量")
    @TableField(exist = false)
    private BigDecimal unEntryNum;

    @ApiModelProperty("预计到货数量")
    private BigDecimal expectNum;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

    @ApiModelProperty("销售单Id")
    private Long saleId;

    @ApiModelProperty("销售单编码")
    private String saleCode;

    @ApiModelProperty("销售类型")
    private Integer saleType;

    @ApiModelProperty("销售单制单人名称")
    private String saleCreateName;

    /**
     * 长（cm）。updateStrategy=ALWAYS：编辑清空后 null 也需更新到库（否则 updateById 跳过 null 导致删不掉）
     */
    @ApiModelProperty("长(cm)")
    @BigDecimalCustomize(scale = 1)
    @TableField(value = "length_cm", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lengthCm;

    /**
     * 宽（cm）
     */
    @ApiModelProperty("宽(cm)")
    @BigDecimalCustomize(scale = 1)
    @TableField(value = "width_cm", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal widthCm;

    /**
     * 高（cm）
     */
    @ApiModelProperty("高(cm)")
    @BigDecimalCustomize(scale = 1)
    @TableField(value = "height_cm", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal heightCm;

    /**
     * 体积（cm³），由 长 × 宽 × 高 自动计算得到；最多 6 位小数（长宽高各 1 位小数，乘积最多 6 位）
     * 精度已对齐拣配包装单包裹信息：DB volume_cm3 = DECIMAL(65,6)，长宽高 = DECIMAL(20,6)
     */
    @ApiModelProperty("体积(cm³)，由长×宽×高自动计算")
    @BigDecimalCustomize(scale = 6)
    @TableField(value = "volume_cm3", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal volumeCm3;

    /**
     * 毛重（kg）
     * 注意：不要加 @BigDecimalCustomize(scale = 1)，前端允许录入 6 位小数，
     * 该注解只在出参序列化时生效，会把 6 位小数四舍五入成 1 位（表现为编辑页能填 6 位、详情页只显示 1 位）。
     * 与净重 netWeightKg 及拣配包装单 WmsPackingParcelGroup.grossWeight 保持一致，走全局默认精度。
     */
    @ApiModelProperty("毛重(kg)")
    @TableField(value = "gross_weight_kg", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal grossWeightKg;

    /**
     * 净重（kg）
     */
    @ApiModelProperty("净重(kg)")
    @TableField(value = "net_weight_kg", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal netWeightKg;


}
