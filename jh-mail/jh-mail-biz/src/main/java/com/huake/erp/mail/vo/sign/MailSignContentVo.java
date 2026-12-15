package com.huake.erp.mail.vo.sign;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.mail.enums.MailSignVariableEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件签名变量(MailSignVariable)实体类
 *
 * @author sunxk
 * @since 2023-09-21
 */

@Getter
@Setter
@ToString
@ApiModel(value = "MailSignContentVo", description = "邮件签名内容 VO")
public class MailSignContentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 443391167171058658L;

    @ApiModelProperty("中文姓名")
    private String userNameCn = "";

    @ApiModelProperty("英文姓名")
    private String userNameEn = "";

    @ApiModelProperty("岗位中文名称")
    private String userPostCn = "";

    @ApiModelProperty("岗位英文名称")
    private String userPostEn = "";

    @ApiModelProperty("工作电话")
    private String phoneNumber = "";

    @ApiModelProperty("联系电话")
    private String contactNumber = "";

    @ApiModelProperty("whatsapp")
    private String whatsapp = "";

    @ApiModelProperty("wechat")
    private String wechat = "";

    @ApiModelProperty("skype")
    private String skype = "";

    @ApiModelProperty("qq")
    private String qq = "";

    @ApiModelProperty("facebook")
    private String facebook = "";

    @ApiModelProperty("linkedin")
    private String linkedin = "";

    @ApiModelProperty("twitter")
    private String twitter = "";


    @ApiModelProperty("公司名称")
    private String orgName = "";

    @ApiModelProperty("公司英文名称")
    private String orgNameEn = "";

    @ApiModelProperty("公司网址")
    private String website = "";

    @ApiModelProperty("公司中文地址")
    private String addressCn = "";

    @ApiModelProperty("公司英文地址")
    private String addressEn = "";

    @ApiModelProperty("公司邮箱编码")
    private String postCode = "";


    @ApiModelProperty("品牌网址")
    private String brandSite = "";

    @ApiModelProperty("品牌中文名称")
    private String brandNameCn = "";

    @ApiModelProperty("品牌英文名称")
    private String brandNameEn = "";

    @ApiModelProperty("品牌LOGO")
    private String brandLogoId = "";

    @ApiModelProperty("品牌固定电话")
    private String telephone = "";

    @ApiModelProperty("品牌经营地址")
    private String businessAddress = "";

    @ApiModelProperty("品牌经营英文地址")
    private String businessAddressEn = "";

    @ApiModelProperty("品牌邮政编码")
    private String brandPostCode = "";


    /**
     * 签名组装后数据
     *
     * @param mataData 签名元数据
     * @return 组装后数据
     */
    public String getContent(String mataData) {
        if (CharSequenceUtil.isBlank(mataData)) {
            return null;
        }
        mataData = mataData.replace(MailSignVariableEnum.USER_NAME_CN.getVariableField(), this.userNameCn);
        mataData = mataData.replace(MailSignVariableEnum.USER_NAME_EN.getVariableField(), this.userNameEn);
        mataData = mataData.replace(MailSignVariableEnum.USER_POST_CN.getVariableField(), this.userPostCn);
        mataData = mataData.replace(MailSignVariableEnum.USER_POST_EN.getVariableField(), this.userPostEn);
        mataData = mataData.replace(MailSignVariableEnum.PHONE_NUMBER.getVariableField(), this.phoneNumber);
        mataData = mataData.replace(MailSignVariableEnum.CONTACT_NUMBER.getVariableField(), this.contactNumber);
        mataData = mataData.replace(MailSignVariableEnum.WHATSAPP.getVariableField(), this.whatsapp);
        mataData = mataData.replace(MailSignVariableEnum.WECHAT.getVariableField(), this.wechat);
        mataData = mataData.replace(MailSignVariableEnum.SKYPE.getVariableField(), this.skype);
        mataData = mataData.replace(MailSignVariableEnum.QQ.getVariableField(), this.qq);
        mataData = mataData.replace(MailSignVariableEnum.FACEBOOK.getVariableField(), this.facebook);
        mataData = mataData.replace(MailSignVariableEnum.LINKEDIN.getVariableField(), this.linkedin);
        mataData = mataData.replace(MailSignVariableEnum.TWITTER.getVariableField(), this.twitter);

        mataData = mataData.replace(MailSignVariableEnum.ORG_NAME.getVariableField(), this.orgName);
        mataData = mataData.replace(MailSignVariableEnum.ORG_NAME_EN.getVariableField(), this.orgNameEn);
        mataData = mataData.replace(MailSignVariableEnum.WEBSITE.getVariableField(), this.website);
        mataData = mataData.replace(MailSignVariableEnum.ADDRESS_CN.getVariableField(), this.addressCn);
        mataData = mataData.replace(MailSignVariableEnum.ADDRESS_EN.getVariableField(), this.addressEn);
        mataData = mataData.replace(MailSignVariableEnum.POST_CODE.getVariableField(), this.postCode);


        mataData = mataData.replace(MailSignVariableEnum.BRAND_SITE.getVariableField(), this.brandSite);
        mataData = mataData.replace(MailSignVariableEnum.BRAND_NAME_CN.getVariableField(), this.brandNameCn);
        mataData = mataData.replace(MailSignVariableEnum.BRAND_NAME_EN.getVariableField(), this.brandNameEn);
        mataData = mataData.replace(MailSignVariableEnum.BRAND_LOGO_ID.getVariableField(), this.brandLogoId);
        mataData = mataData.replace(MailSignVariableEnum.TELEPHONE.getVariableField(), this.telephone);
        mataData = mataData.replace(MailSignVariableEnum.BUSINESS_ADDRESS.getVariableField(), this.businessAddress);
        mataData = mataData.replace(MailSignVariableEnum.BUSINESS_ADDRESS_EN.getVariableField(),
                this.businessAddressEn);
        mataData = mataData.replace(MailSignVariableEnum.BRAND_POST_CODE.getVariableField(), this.brandPostCode);

        return mataData;
    }


}

