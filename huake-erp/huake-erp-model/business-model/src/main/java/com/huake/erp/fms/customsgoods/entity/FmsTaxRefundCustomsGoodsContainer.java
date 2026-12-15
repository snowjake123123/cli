package com.huake.erp.fms.customsgoods.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 货物报关单集装箱明细。
 *
 * <p><b>不继承 BaseModel</b>：明细随票物理删除（业务口径，2026-11-10），表无 delete_flag 列，
 * 而父类的 @TableLogic 字段会把该列写回一切 MP 生成 SQL——故明细实体自带审计与租户字段
 * （fill 注解与 BaseModel 相同，DefaultDbFieldHandler 按字段名填充，行为不变）。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_goods_container")
public class FmsTaxRefundCustomsGoodsContainer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty("创建人ID")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @ApiModelProperty("最后修改人ID")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty("最后修改时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty("货物报关单主表ID")
    private Long declarationId;

    @ApiModelProperty("报关单号")
    @Size(max = 32, message = "「报关单号」不能超过 32 字符")
    private String customsNo;

    @ApiModelProperty("集装箱号")
    @Size(max = 11, message = "「集装箱号」不能超过 11 字符")
    private String containerNo;

    @ApiModelProperty("规格尺寸")
    @Size(max = 8, message = "「规格」不能超过 8 字符")
    private String spec;

    @ApiModelProperty("集装箱自重(KG)")
    @Digits(integer = 13, fraction = 7, message = "「毛重(KG)」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal weightKg;

    @ApiModelProperty("拼箱标识：1整箱、2拼箱")
    private Integer lclFlag;

    @ApiModelProperty("商品项号关系")
    @Size(max = 64, message = "「商品项对应关系」不能超过 64 字符")
    private String itemRelation;

    @ApiModelProperty("备注")
    @Size(max = 256, message = "「备注」不能超过 256 字符")
    private String remark;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
