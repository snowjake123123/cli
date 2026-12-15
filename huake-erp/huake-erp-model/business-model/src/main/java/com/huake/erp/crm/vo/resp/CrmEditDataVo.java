package com.huake.erp.crm.vo.resp;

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
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 客户修改数据
 *
 * @author kimi
 * @since 2023-02-23
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel(value = "客户修改数据")
@NoArgsConstructor
@EditModel
public class CrmEditDataVo implements EditBase {
    private static final long serialVersionUID = -7594403046048776281L;
    /**
     * 客户id
     */
    @EditDataId
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 客户编码
     */
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    @FieldName(value = "客户名称", plateName = PlateNameEnum.BASE)
    private String customerName;
    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    @FieldName(value = "客户简称", plateName = PlateNameEnum.BASE)
    private String customerShortName;
    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态")
    @FieldName(value = "成交状态", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair dealStatusPair;
    private String dealStatus;
    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态 取接口匹配值")
    @FieldName(value = "跟进状态", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair traceStatusPair;
    private String traceStatusName;
    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级")
    @FieldName(value = "客户等级", plateName = PlateNameEnum.DETAIL)
    private String customerLevelName;
    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源")
    @FieldName(value = "客户来源", plateName = PlateNameEnum.DETAIL)
    private String customerSourceName;
    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型 取接口匹配值")
    @FieldName(value = "客户类型", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair customerTypePair;
    private String customerTypeName;
    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    @FieldName(value = "业务类型", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair businessTypePair;
    private String businessTypeName;

    @ApiModelProperty("客户分管人信息")
    @FieldName(value = "分管人", type = FieldTypeEnum.COLL)
    private String chargeUserName;

    /**
     * 所属国家
     */
    @ApiModelProperty(value = "所属国家")
    @FieldName(value = "国家", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair countryPair;
    private String countryName;
    /**
     * 法人代表
     */
    @ApiModelProperty("法人代表")
    @FieldName(value = "法人代表", plateName = PlateNameEnum.DETAIL)
    private String legalPerson;
    /**
     * 成立日期
     */
    @ApiModelProperty("成立日期")
    @FieldName(value = "成立日期", plateName = PlateNameEnum.DETAIL)
    private String establishDate;
    /**
     * 经营地址
     */
    @ApiModelProperty("经营地址")
    @FieldName(value = "经营地址", plateName = PlateNameEnum.DETAIL)
    private String businessAddress;
    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
    @FieldName(value = "邮政编码", plateName = PlateNameEnum.DETAIL)
    private String postCode;
    /**
     * 公司总机
     */
    @ApiModelProperty("公司总机")
    @FieldName(value = "公司总机", plateName = PlateNameEnum.DETAIL)
    private String telephone;
    /**
     * 公司网址
     */
    @ApiModelProperty("公司网址")
    @FieldName(value = "公司网址", plateName = PlateNameEnum.DETAIL)
    private String website;
    /**
     * 证件类型
     */
    @ApiModelProperty("证件类型")
    @FieldName(value = "证件类型", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair certificatesTypePair;
    private String certificatesType;
    /**
     * 证件号
     */
    @ApiModelProperty("证件号")
    @FieldName(value = "证件号码", plateName = PlateNameEnum.DETAIL)
    private String certificatesNo;
    /**
     * 经营范围
     */
    @ApiModelProperty("经营范围")
    @FieldName(value = "经营范围", plateName = PlateNameEnum.DETAIL)
    private String businessScope;
    /**
     * 收款条件(字典值 sys_dict_data)
     */
    @ApiModelProperty("收款条件")
    private String collectionTerms;
    /**
     * 收款条件
     */
    @ApiModelProperty("收款条件")
    @FieldName(value = "收款条件", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair collectionTermsPair;
    /**
     * 信用额度
     */
    @ApiModelProperty("信用额度")
    @FieldName(value = "信用额度", plateName = PlateNameEnum.DETAIL, type = FieldTypeEnum.BIG_DECIMAL)
    private String creditLine;

    @ApiModelProperty("客户所属部门信息")
    @FieldName(value = "所属部门", type = FieldTypeEnum.COLL)
    private String deptName;

    /**
     * @return 填充
     */
    @Override
    public Long getMId() {
        return getCustomerId();
    }
}
