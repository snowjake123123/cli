package com.huake.erp.crm.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 睿贝客户档案导入vo
 *
 * @author kimi
 * @since 2023-12-27
 **/
@Getter
@Setter
@ApiModel(description = "睿贝客户档案导入信息")
@EditModel
public class RebeeCustomerImportVo extends RowIndex implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    @ExcelIgnore
    private Long customerId;

    @ExcelProperty(value = "客户编码", index = 0)
    @Size(max = 64, message = "{Size.RebeeCustomerImportVo.customerCode}")
    @FieldName(value = "客户编码")
    private String customerCode;

    @ExcelProperty(value = "公司名称", index = 1)
    private String customerName;

    @ExcelProperty(value = "公司简称", index = 2)
    private String customerShortName = "";

    /**
     * 成交状态code
     */
    @ExcelIgnore
    private String dealStatus;

    /**
     * 跟进状态label
     */
    @ExcelProperty(value = "跟进状态", index = 3)
    private String traceStatusName;

    /**
     * 跟进状态code
     */
    @ExcelIgnore
    private String traceStatus;
    /**
     * 区域--睿贝
     */
    @ApiModelProperty("区域--睿贝")
    @ExcelProperty(value = "区域", index = 4)
    private String rebeeRegionName;
    /**
     * 区域
     */
    @ApiModelProperty("区域")
    @ExcelIgnore
    private Integer region;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家 id")
    @ExcelIgnore
    private Long countryId;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家名称")
    @ExcelIgnore
    private String countryName;
    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    @ExcelIgnore
    private Long provinceId;
    /**
     * 所属省份|所在州 名称
     */
    @ApiModelProperty("所属省份|所在州 名称")
    @ExcelIgnore
    private String provinceName;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    @ExcelIgnore
    private Long cityId;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 名称")
    @ExcelIgnore
    private String cityName;
    /**
     * 经营地址
     */
    @ExcelProperty(value = "公司地址", index = 5)
    private String businessAddress;
    /**
     * 公司总机
     */
    @ApiModelProperty("公司总机")
    @ExcelProperty(value = "公司电话", index = 7)
    private String telephone;
    /**
     * 邮政编码
     */
    @ExcelProperty(value = "公司邮编", index = 9)
    private String postCode;

    /**
     * 公司网址
     */
    @ExcelProperty(value = "公司网站", index = 10)
    private String website;


    /**
     * 客户等级
     */
    @ExcelProperty(value = "客户等级", index = 11)
    private String customerLevelName;
    /**
     * 客户等级
     */
    @ExcelIgnore
    private Integer customerLevel;
    /**
     * 客户来源
     */
    @ExcelProperty(value = "客户来源", index = 12)
    private String customerSourceName;

    @ExcelIgnore
    private Long customerSource;
    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "客户类型", index = 13)
    private String customerTypeName;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private String customerType;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "业务类型", index = 14)
    @Size(max = 255, message = "{Size.RebeeCustomerImportVo.businessTypeName}")
    private String businessTypeName;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private Long businessType;

    @ApiModelProperty(value = "创建人", hidden = true)
    @ExcelIgnore
    private Long createBy;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @ExcelProperty(value = "创建人", index = 15)
    @Size(max = 255, message = "{Size.RebeeCustomerImportVo.createName}")
    private String createName;

    /**
     * 客户备注
     */
    @ApiModelProperty("客户备注")
    @ExcelProperty(value = "备注", index = 16)
    private String remarks;
    /**
     * 分管人姓名
     */
    @ExcelProperty(value = "分管人", index = 17)
    @Size(max = 512, message = "{Size.RebeeCustomerImportVo.chargeUserNames}")
    private String chargeUserNames;
    /**
     * 分管人
     */
    @ExcelIgnore
    private List<CrmChargeUser> chargeUsers;

    @ExcelIgnore
    List<RebeeCustomerContactImportVo> contactImportVos;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ExcelProperty(value = "关注产品", index = 36)
    private String focusProduct;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @ExcelProperty(value = "创建时间", index = 37)
    private String createTimeStr;
    @ExcelIgnore
    private Date createTime;

    /**
     * 赊账额度,信用额度
     */
    @ExcelProperty(value = "赊账额度", index = 41)
    @Size(message = "{Size.RebeeCustomerImportVo.creditLineText}", max = 10)
    private String creditLineText;

    /**
     * 信用额度
     */
    @ExcelIgnore
    private BigDecimal creditLine;

    /**
     * 跟单员
     */
    @ExcelProperty(value = "跟单员", index = 52)
    @Size(message = "{Size.RebeeCustomerImportVo.merchandiser}", max = 255)
    private String merchandiser;

    @ExcelProperty(value = "联系人", index = 19)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.contactName}")
    private String contactName;

    @ApiModelProperty("联系人是否默认")
    @ExcelIgnore
    private Integer isDefault;
    @ExcelProperty(value = "主联系人", index = 20)
    private String isDefaultName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 21)
    private String sexName;
    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelIgnore
    private String sex;
    @ExcelProperty(value = "电子邮件", index = 22)
    private String commonMail;
    @ExcelProperty(value = "电话", index = 23)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.phone}")
    private String phone;

    @ExcelProperty(value = "手机", index = 24)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.cellphone}")
    private String cellphone;
    @ExcelProperty(value = "职位", index = 25)
    private String duty;

    @ApiModelProperty(value = "TradeManager")
    @ExcelProperty(value = "TradeManager", index = 26)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.tradeManager}")
    private String tradeManager;

    @ApiModelProperty(value = "Skype")
    @ExcelProperty(value = "Skype", index = 27)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.skype}")
    private String skype;
    @ExcelProperty(value = "Whatsapp", index = 29)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.whatsapp}")
    private String whatsapp;
    @ExcelProperty(value = "QQ", index = 30)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.qq}")
    private String qq;
    @ExcelProperty(value = "微信", index = 31)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.wechat}")
    private String wechat;

    @ApiModelProperty(value = "Facebook")
    @ExcelProperty(value = "facebook", index = 32)
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.facebook}")
    private String facebook;

    @ApiModelProperty(value = "Linkedin")
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.linkedin}")
    @ExcelProperty(value = "linkedin", index = 33)
    private String linkedin;

    @ApiModelProperty(value = "Twitter")
    @Size(max = 100, message = "{Size.RebeeCustomerImportVo.twitter}")
    @ExcelProperty(value = "twitter", index = 34)
    private String twitter;

    @ApiModelProperty(value = "联系人备注")
    @ExcelProperty(value = "联系人备注", index = 35)
    @Size(message = "{Size.RebeeCustomerImportVo.contactRemarks}", max = 255)
    private String contactRemarks;

    @ApiModelProperty("最后联系时间")
    @ExcelProperty(value = "最后联系时间", index = 68)
    private String contactTimeStr;

    @ExcelIgnore
    private Date contactTime;

}
