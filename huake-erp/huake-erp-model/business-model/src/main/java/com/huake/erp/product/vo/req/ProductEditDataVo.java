package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 产品修改记录数据
 *
 * @author kimi
 * @since 2023-02-22
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "ProductEditDataVo", description = "产品修改记录数据Vo")
@NoArgsConstructor
public class ProductEditDataVo implements EditBase {

    @Serial
    private static final long serialVersionUID = -714978977437647656L;

    /**
     * 主键id
     */
    @EditDataId
    @NotNull(message = "{NotNull.ProductEditDataVo.pdId}")
    @ApiModelProperty(value = "产品主键")
    private Long pdId;
    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称")
    @FieldName(value = "中文名称")
    private String pdCnName;
    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称")
    @FieldName("英文名称")
    private String pdEnName;
    /**
     * 产品中文规格
     */
    @ApiModelProperty(value = "产品中文规格")
    @FieldName(value = "中文规格", plateName = PlateNameEnum.DETAIL)
    private String specsCnName;
    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    @FieldName(value = "英文规格", plateName = PlateNameEnum.DETAIL)
    private String specsEnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty(value = "产品中文型号")
    @FieldName("中文型号")
    private String pdCnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    @FieldName("英文型号")
    private String pdEnModel;
    /**
     * 产品类型 0:在售 1:下架 2:回收站
     */
    @ApiModelProperty(value = "产品类型详情：在售 ,下架 ,回收站")
    @FieldName(value = "产品状态", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair pdTypePair;
    private String pdType;
    /**
     * 海关中文名称
     */
    @ApiModelProperty(value = "海关中文名称")
    @FieldName(value = "海关中文名称", plateName = PlateNameEnum.DETAIL)
    private String customsCnName;
    /**
     * 海关英文名称
     */
    @ApiModelProperty(value = "海关英文名称")
    @FieldName(value = "海关英文名称", plateName = PlateNameEnum.DETAIL)
    private String customsEnName;
    /**
     * 海关编码
     */
    @ApiModelProperty(value = "海关编码")
    @FieldName(value = "海关编码", plateName = PlateNameEnum.DETAIL)
    private String customsCode;
    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位详情")
    @FieldName(value = "计量单位", plateName = PlateNameEnum.DETAIL)
    private String meterUnitName;
    /**
     * 计量单位英文名称
     */
    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;
    /**
     * 海关计量单位
     */
    @ApiModelProperty(value = "海关计量单位详情")
    @FieldName(value = "海关计量单位", plateName = PlateNameEnum.DETAIL)
    private String customsUnitName;
    /**
     * 分类
     */
    @ApiModelProperty("产品分类")
    @FieldName(value = "产品分类", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String categoryName;

    @Override
    public Long getMId() {
        return getPdId();
    }
}
