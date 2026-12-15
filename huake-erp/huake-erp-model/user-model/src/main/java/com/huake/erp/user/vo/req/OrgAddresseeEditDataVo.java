package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 组织收信人修改字段vo
 *
 * @author kimi
 * @since 2022-11-16
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel(value = "OrgAddresseeEditDataVo", description = "组织收信人修改字段vo")
@EditModel
public class OrgAddresseeEditDataVo implements EditBase {

    /**
     * 收件人id
     */
    @ApiModelProperty("收件id")
    @EditDataId
    private Long id;
    /**
     * 组织的id
     */
    @ApiModelProperty("组织的id")
    private Long orgId;
    /**
     * 收件人名称
     */
    @ApiModelProperty("收件人")
    @FieldName(value = "收件人", plateName = PlateNameEnum.RECEIVE)
    private String addresseeName;
    /**
     * 收件人电话
     */
    @ApiModelProperty("收件人电话")
    @FieldName(value = "收件人电话", plateName = PlateNameEnum.RECEIVE)
    private String addresseePhone;
    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
    @FieldName(value = "邮政编码", plateName = PlateNameEnum.RECEIVE)
    private String postCode;
    /**
     * 是否默认收件0是1否
     */
    @ApiModelProperty("是否默认收件0是1否")
    @FieldName(value = "是否默认", plateName = PlateNameEnum.RECEIVE, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair isDefaultPair;
    private String isDefault;
    /**
     * 收件地址
     */
    @ApiModelProperty("收件人地址")
    @FieldName(value = "收件人地址", plateName = PlateNameEnum.RECEIVE)
    private String addresseeAddress;

    @Override
    public Long getMId() {
        return getOrgId();
    }
}

