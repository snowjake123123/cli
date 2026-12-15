package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 修改分类参数接受对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Data
@ApiModel("修改分类参数接受对象")
@EditModel
public class BpBatchEditReqVo {

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

    @ApiModelProperty(value = "关联类型 0-供货商 1-承运商 2-服务商  枚举维护")
    private Integer objType;

    @ApiModelProperty("分类ids")
    private List<Long> categoryIds;

    @ApiModelProperty(value = "分类名称，以逗号隔开")
    @FieldName(value = "分类", plateName = PlateNameEnum.BASE)
    private String categoryName;
    /**
     * 分管人ids
     */
    @ApiModelProperty("分管人ids")
    private List<Long> chargeUserIds;
    /**
     * 分管人姓名，逗号隔开
     */
    @ApiModelProperty("分管人姓名，逗号隔开")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String chargeUserName;

    /**
     * 供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星
     */
    @ApiModelProperty("供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    @FieldName(value = "供货商等级", plateName = PlateNameEnum.BASE)
    private String supplierLevel;

}
