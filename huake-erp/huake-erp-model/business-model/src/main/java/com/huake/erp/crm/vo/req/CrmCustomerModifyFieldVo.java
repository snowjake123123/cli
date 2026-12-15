package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 客户字段修改
 *
 * @author heyangyang
 * @since 2022-12-06
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerModifyFieldsVo", description = "CrmCustomerModifyFieldsVo对象")
@EditModel
public class CrmCustomerModifyFieldVo implements Serializable {

    /**
     * id主键的集合
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.CrmCustomerModifyFieldVo.customerIds}")
    @Size(min = 1, message = "{Size.CrmCustomerModifyFieldVo.customerIds}")
    private List<Long> customerIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态 取值接口：/dict/data/type/crm_follow_up_status")
    @Size(max = 128, message = "{Size.CrmCustomerModifyFieldVo.traceStatus}")
    private String traceStatus;
    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态详情")
    @FieldName(value = "跟进状态", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair traceStatusPair;
    private String traceStatusName;

    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级 1-5 分别代表1-5级")
    @Range(min = 1, max = 5, message = "{Range.CrmCustomerModifyFieldVo.customerLevel}")
    private Integer customerLevel;
    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级详情")
    @FieldName(value = "客户等级", plateName = PlateNameEnum.DETAIL)
    private String customerLevelName;
    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源详情")
    @FieldName(value = "客户来源", plateName = PlateNameEnum.DETAIL)
    private String customerSourceName;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型必填 取值接口：/dict/data/type/crm_customer_type")
    @Size(max = 128, message = "{Size.CrmCustomerModifyFieldVo.customerType}")
    private String customerType;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型详情")
    @FieldName(value = "客户类型", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair customerTypePair;
    private String customerTypeName;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型必填 先不输入值，后期需要提供接口")
    private Long businessType;
    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型详情")
    @FieldName(value = "业务类型", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair businessTypePair;
    private String businessTypeName;

    @ApiModelProperty("所属部门")
    private List<Long> deptIds;

    @ApiModelProperty("客户所属部门，以逗号隔开")
    @FieldName(value = "所属部门", plateName = PlateNameEnum.BASE)
    private String deptNames;

    public KeyValuePair getBusinessTypePair() {
        return KeyValuePair.of(businessType, businessTypeName);
    }

    public KeyValuePair getCustomerTypePair() {
        return KeyValuePair.of(Long.valueOf(customerType), customerTypeName);
    }

    public KeyValuePair getTraceStatusPair() {
        return KeyValuePair.of(Long.valueOf(traceStatus), traceStatusName);
    }
}
