package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 主营行业修改数据字段
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-05
 */
@Getter
@Setter
@ToString
@ApiModel("主营行业修改数据字段")
public class MainIndustryEditDataVo implements EditBase {

    @ApiModelProperty("id")
    @EditDataId
    private Long industryId;

    @ApiModelProperty("主营行业版本号")
    @FieldName(value = "主营行业版本号", plateName = PlateNameEnum.BASE)
    private String industryVersion;

    @ApiModelProperty("行业名称")
    @FieldName(value = "行业名称", plateName = PlateNameEnum.BASE)
    private String name;

    @ApiModelProperty("行业分类")
    @FieldName(value = "行业分类", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String categoryName;

    @ApiModelProperty("中文应用方案")
    @FieldName(value = "中文应用方案", plateName = PlateNameEnum.BASE)
    private String fileName;

    @ApiModelProperty("英文应用方案")
    @FieldName(value = "英文应用方案", plateName = PlateNameEnum.BASE)
    private String enFileName;

    @ApiModelProperty("行业简介")
    @FieldName(value = "行业简介", plateName = PlateNameEnum.BASE)
    private String introduction;

    @ApiModelProperty("行业备注")
    @FieldName(value = "行业备注", plateName = PlateNameEnum.BASE)
    private String remarks;

    @Override
    public Long getMId() {
        return getIndustryId();
    }
}
