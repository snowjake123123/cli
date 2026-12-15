package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 承运商修改数据字段
 *
 * @author kimi
 * @since 2023-02-24
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "BpSupplierEditDataVo", description = "供货商修改数据字段")
@EditModel
public class BpCarrierEditDataVo implements EditBase {

    /**
     * 承运商id
     */
    @ApiModelProperty("承运商id")
    @EditDataId
    private Long carrierId;
    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称")
    @FieldName(value = "承运商名称", plateName = PlateNameEnum.BASE)
    private String carrierName;
    /**
     * 供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星
     */
    @ApiModelProperty("承运商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    @FieldName(value = "承运商等级", plateName = PlateNameEnum.BASE)
    private String carrierLevel;
    /**
     * 国家
     */
    @ApiModelProperty(value = "国家")
    @FieldName(value = "国家", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair countryPair;
    private String countryName;
    /**
     * 付款条件
     */
    @ApiModelProperty("付款条件;0:按订单收款，1:指定日期收款, 2:按账期收款")
    @FieldName(value = "付款条件", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair paymentTermsPair;
    private String paymentTerms;
    /**
     * 经营地址
     */
    @ApiModelProperty(value = "经营地址")
    @FieldName(value = "经营地址", plateName = PlateNameEnum.DETAIL)
    private String businessAddress;
    /**
     * 供货商分管人
     */
    @ApiModelProperty("分管人")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String chargeUserName;
    /**
     * 供货商分类
     */
    @ApiModelProperty("分类")
    @FieldName(value = "分类", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String categoryName;

    @Override
    public Long getMId() {
        return getCarrierId();
    }
}
