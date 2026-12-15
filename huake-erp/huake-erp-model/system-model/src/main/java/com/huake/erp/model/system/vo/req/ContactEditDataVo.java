package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditCode;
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
 * 客户联系人信息表修改记录字段
 *
 * @author kimi
 * @since 2023-02-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmContactEditDataVo", description = "联系人信息表查询结果实体类")
@EditModel
public class ContactEditDataVo implements EditBase {
    /**
     * 联系人id
     */
    @EditDataId
    @ApiModelProperty(value = "联系人id")
    private Long contactId;
    /**
     * 联系人编号
     */
    @ApiModelProperty(value = "编号")
    @EditCode
    private String contactCode;
    /**
     * 所属模块id
     */
    @ApiModelProperty(value = "所属模块id")
    private Long moduleId;
    /**
     * 联系人名称
     */
    @ApiModelProperty(value = "姓名")
    @FieldName(value = "姓名", plateName = PlateNameEnum.CONTACT)
    private String contactName;
    /**
     * 联系人职务
     */
    @ApiModelProperty(value = "职务")
    @FieldName(value = "职务", plateName = PlateNameEnum.CONTACT)
    private String duty;
    /**
     * 座机电话
     */
    @ApiModelProperty(value = "固定座机")
    @FieldName(value = "固定座机", plateName = PlateNameEnum.CONTACT)
    private String telephone;
    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    @FieldName(value = "联系电话", plateName = PlateNameEnum.CONTACT)
    private String mobilePhone;
    /**
     * 联系电话
     */
    @ApiModelProperty(value = "工作电话")
    @FieldName(value = "工作电话", plateName = PlateNameEnum.CONTACT)
    private String workPhone;
    /**
     * 常用邮箱
     */
    @ApiModelProperty(value = "常用邮箱")
    @FieldName(value = "常用邮箱", plateName = PlateNameEnum.CONTACT)
    private String commonMail;
    /**
     * 钉钉
     */
    @ApiModelProperty(value = "钉钉")
    @FieldName(value = "钉钉", plateName = PlateNameEnum.CONTACT)
    private String dingTalk;

    /**
     * 微信号
     */
    @ApiModelProperty(value = "微信号")
    @FieldName(value = "微信", plateName = PlateNameEnum.CONTACT)
    private String wechat;
    /**
     * QQ号
     */
    @ApiModelProperty(value = "QQ号")
    @FieldName(value = "QQ", plateName = PlateNameEnum.CONTACT)
    private String qq;
    /**
     * 联系人性别详情 0男1女
     */
    @ApiModelProperty(value = "联系人性别 0男1女")
    @FieldName(value = "性别", plateName = PlateNameEnum.CONTACT)
    private String sexDetail;
    /**
     * 备用邮箱
     */
    @ApiModelProperty(value = "备用邮箱")
    @FieldName(value = "备用邮箱", plateName = PlateNameEnum.CONTACT)
    private String alternativeMail;
    /**
     * WhatsApp账号
     */
    @ApiModelProperty(value = "WhatsApp账号")
    @FieldName(value = "Whatsapp", plateName = PlateNameEnum.CONTACT)
    private String whatapps;
    /**
     * 是否默认联系人 0是 1否
     */
    @ApiModelProperty(value = "是否默认联系人 0是 1否")
    @FieldName(value = "是否默认", plateName = PlateNameEnum.CONTACT, type = FieldTypeEnum.KEY_VALUE_PAIR)
    private KeyValuePair isDefaultPair;
    private String isDefault;

    @ApiModelProperty(value = "Instagram")
    @FieldName(value = "Instagram", plateName = PlateNameEnum.CONTACT)
    private String instagram;

    @ApiModelProperty(value = "Facebook")
    @FieldName(value = "Facebook", plateName = PlateNameEnum.CONTACT)
    private String facebook;

    @ApiModelProperty(value = "Pinterest")
    @FieldName(value = "Pinterest", plateName = PlateNameEnum.CONTACT)
    private String pinterest;

    @ApiModelProperty(value = "Skype")
    @FieldName(value = "Skype", plateName = PlateNameEnum.CONTACT)
    private String skype;

    @ApiModelProperty(value = "TikTok")
    @FieldName(value = "TikTok", plateName = PlateNameEnum.CONTACT)
    private String tikTok;

    @ApiModelProperty(value = "阿里千牛")
    @FieldName(value = "阿里千牛", plateName = PlateNameEnum.CONTACT)
    private String alibabaQianNiu;

    @ApiModelProperty(value = "抖音")
    @FieldName(value = "抖音", plateName = PlateNameEnum.CONTACT)
    private String douYin;

    @ApiModelProperty(value = "youTobe")
    @FieldName(value = "youTobe", plateName = PlateNameEnum.CONTACT)
    private String youTobe;
    @FieldName(value = "Linkedin", plateName = PlateNameEnum.CONTACT)
    @ApiModelProperty(value = "Linkedin")
    private String linkedin;
    @FieldName(value = "TradeManager", plateName = PlateNameEnum.CONTACT)
    @ApiModelProperty(value = "TradeManager")
    private String tradeManager;
    @FieldName(value = "Twitter", plateName = PlateNameEnum.CONTACT)
    @ApiModelProperty(value = "Twitter")
    private String twitter;

    @Override
    public Long getMId() {
        return getModuleId();
    }
}

