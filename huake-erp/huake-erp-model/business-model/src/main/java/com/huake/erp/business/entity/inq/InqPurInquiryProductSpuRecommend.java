package com.huake.erp.business.entity.inq;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.YesNoEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购询价单推荐产品SPU信息表(InqPurInquiryProductSpuRecommend)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_product_spu_recommend")
@ApiModel(value = "InqPurInquiryProductSpuRecommend对象", description = "采购询价单推荐产品SPU信息表")
public class InqPurInquiryProductSpuRecommend implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "采购/销售询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "关联的销售询价主产品id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价）")
    private Integer isQuoted;

    /**
     * 是否包含合并成果：0否、1是，供保护成果和识别旧端协议使用。
     */
    @ApiModelProperty(value = "合并成果标记：0否、1是")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer mergeFlag = YesNoEnum.NO.getValue();

    @ApiModelProperty(value = "产品id（已建档产品ID，未建档则为空）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String pdCode;

    @ApiModelProperty(value = "产品名称（限长50）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号（限长50）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String specsCnName;

    @ApiModelProperty(value = "计量单位中文名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String meterUnitEnName;

    @ApiModelProperty("单位符号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String meterUnitSymbol;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    public String getCodeName() {
        return (CharSequenceUtil.isBlank(getPdCode()) ? "" : getPdCode()) + " " + getPdCnName();
    }
}
