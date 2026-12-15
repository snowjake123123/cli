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
 * 货物报关单商品明细。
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
@TableName("fms_tax_refund_customs_goods_item")
public class FmsTaxRefundCustomsGoodsItem implements Serializable {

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

    @ApiModelProperty("项号")
    private Integer lineNo;

    @ApiModelProperty("商品编号")
    @Size(max = 16, message = "「商品编号」不能超过 16 字符")
    private String goodsCode;

    @ApiModelProperty("商品名称")
    @Size(max = 256, message = "「商品名称」不能超过 256 字符")
    private String goodsName;

    @ApiModelProperty("规格型号")
    @Size(max = 256, message = "「规格型号」不能超过 256 字符")
    private String specModel;

    @ApiModelProperty("成交数量")
    @Digits(integer = 13, fraction = 7, message = "「成交数量」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal qty;

    @ApiModelProperty("成交计量单位")
    @Size(max = 16, message = "「成交计量单位」不能超过 16 字符")
    private String unit;

    @ApiModelProperty("单价")
    @Digits(integer = 13, fraction = 7, message = "「单价」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal unitPrice;

    @ApiModelProperty("总价")
    @Digits(integer = 13, fraction = 7, message = "「总价」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal totalPrice;

    @ApiModelProperty("币制")
    @Size(max = 16, message = "「币制」不能超过 16 字符")
    private String currency;

    @ApiModelProperty("币别基础资料ID（m_base_data.base_data_id，baseDataType=Currency；单一导入匹配后回填，未匹配/不一致/批量导入置空）")
    private Long currencyId;

    @ApiModelProperty("法定第一数量")
    @Digits(integer = 13, fraction = 7, message = "「法定第一数量」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal legalQty;

    @ApiModelProperty("法定第一计量单位")
    @Size(max = 16, message = "「法定第一计量单位」不能超过 16 字符")
    private String legalUnit;

    @ApiModelProperty("法定第二数量（格式非法警示并按0入库，未填为空）")
    @Digits(integer = 13, fraction = 7, message = "「法定第二数量」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal legalSecondQty;

    @ApiModelProperty("法定第二计量单位")
    @Size(max = 16, message = "「法定第二计量单位」不能超过 16 字符")
    private String legalSecondUnit;

    @ApiModelProperty("征免方式（商品行，如照章征税；区别于表头征免性质 levy_type）")
    @Size(max = 32, message = "「征免方式」不能超过 32 字符")
    private String levyMode;

    @ApiModelProperty("最终目的国（地区）")
    @Size(max = 64, message = "「最终目的国（地区）」不能超过 64 字符")
    private String destCountry;

    @ApiModelProperty("原产国（地区）")
    @Size(max = 64, message = "「原产国（地区）」不能超过 64 字符")
    private String originCountry;

    @ApiModelProperty("境内目的地/境内货源地")
    @Size(max = 64, message = "「境内目的地/境内货源地」不能超过 64 字符")
    private String domesticSource;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
