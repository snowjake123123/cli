package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditCode;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-18
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel(value = "公司管理修改数据")
@NoArgsConstructor
@EditModel
public class OrgEditDataVo implements EditBase {
    @Serial
    private static final long serialVersionUID = -7292977185204485114L;

    @EditDataId
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    @FieldName(value = "组织名称", plateName = PlateNameEnum.BASE)
    private String orgName;

    @ApiModelProperty("组织代码")
    @FieldName(value = "组织代码", plateName = PlateNameEnum.BASE)
    private String orgNo;

    @EditCode
    @ApiModelProperty("组织编号")
    @FieldName(value = "组织编号", plateName = PlateNameEnum.BASE)
    private String orgCode;

    @ApiModelProperty("中文地址")
    @FieldName(value = "中文地址", plateName = PlateNameEnum.BASE)
    private String addressCn;

    @ApiModelProperty("英文地址")
    @FieldName(value = "英文地址", plateName = PlateNameEnum.BASE)
    private String addressEn;

    @ApiModelProperty("海关编码")
    @FieldName(value = "海关编码", plateName = PlateNameEnum.BASE)
    private String customsCode;

    @ApiModelProperty("邮政编码")
    @FieldName(value = "邮政编码", plateName = PlateNameEnum.BASE)
    private String postCode;

    @ApiModelProperty("企业网址")
    @FieldName(value = "企业网址", plateName = PlateNameEnum.BASE)
    private String website;

    @ApiModelProperty("营销网址")
    @FieldName(value = "营销网址", plateName = PlateNameEnum.BASE)
    private String marketingWebsite;

    @ApiModelProperty("检验检疫号")
    @FieldName(value = "检验检疫号", plateName = PlateNameEnum.BASE)
    private String inspectionQuarantineNo;

    @ApiModelProperty("组织英文名称")
    @FieldName(value = "组织英文名称", plateName = PlateNameEnum.BASE)
    private String orgNameEn;

    @ApiModelProperty("法人姓名")
    @FieldName(value = "法人姓名", plateName = PlateNameEnum.BASE)
    private String legalPersonCn;

    @ApiModelProperty("英文姓名")
    @FieldName(value = "英文姓名", plateName = PlateNameEnum.BASE)
    private String legalPersonEn;

    @ApiModelProperty("营业执照")
    @FieldName(value = "营业执照", plateName = PlateNameEnum.BASE)
    private String businessLicense;

    @ApiModelProperty("联系电话")
    @FieldName(value = "联系电话", plateName = PlateNameEnum.BASE)
    private String phone;

    @ApiModelProperty("公司总机")
    @FieldName(value = "公司总机", plateName = PlateNameEnum.BASE)
    private String fax;

    @ApiModelProperty("电子邮件")
    @FieldName(value = "电子邮件", plateName = PlateNameEnum.BASE)
    private String email;

    @ApiModelProperty("备注")
    @FieldName(value = "备注", plateName = PlateNameEnum.BASE)
    private String remarks;

    /**
     * 公章地址
     */
    @ApiModelProperty("公章")
    @FieldName(value = "公章", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String officialSeal;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    @FieldName(value = "合同专用章", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String contractualOfficialSeal;
    
    @ApiModelProperty("财务专用章")
    @FieldName(value = "财务专用章", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String financialSeal;

    private Long officialSealRelatedId;

    private Long contractualOfficialSealRelatedId;
    private Long financialSealRelatedId;

    @ApiModelProperty("自定义章一")
    @FieldName(value = "自定义章一", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String customSeal1;
    
    @ApiModelProperty("自定义章二")
    @FieldName(value = "自定义章二", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String customSeal2;
    
    @ApiModelProperty("自定义章三")
    @FieldName(value = "自定义章三", plateName = PlateNameEnum.SIGNET, type = FieldTypeEnum.FILE)
    private String customSeal3;

    private Long customSeal1RelatedId;
    private Long customSeal2RelatedId;
    private Long customSeal3RelatedId;

    @ApiModelProperty("系统标题")
    @FieldName(value = "系统标题", plateName = PlateNameEnum.SIGNET)
    private String systemTitle;

    /**
     * @return 填充
     */
    @Override
    public Long getMId() {
        return getOrgId();
    }
}
