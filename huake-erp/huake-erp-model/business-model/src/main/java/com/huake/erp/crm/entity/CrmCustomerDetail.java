package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.user.enums.LangEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * crm_customer_detail
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Setter
@Getter
@TableName("crm_customer_detail")
@EqualsAndHashCode(callSuper = true)
public class CrmCustomerDetail extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(value = "detail_id", type = IdType.ASSIGN_ID)
    private Long detailId;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 区域id
     */
    @ApiModelProperty("区域id")
    private Integer region;
    /**
     * 区域名称
     */
    @ApiModelProperty("区域名称")
    private String regionName;
    /**
     * 区域英文名称
     */
    @ApiModelProperty("区域英文名称")
    private String regionNameEn;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家 id")
    private Integer countryId;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家名称")
    private String countryName;
    /**
     * 所属国家英文名称
     */
    @ApiModelProperty("所属国家英文名称")
    private String countryNameEn;
    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    private Integer provinceId;
    /**
     * 所属省份|所在州 名称
     */
    @ApiModelProperty("所属省份|所在州 名称")
    private String provinceName;
    /**
     * 所属省份|所在州英文名称
     */
    @ApiModelProperty("所属省份|所在州英文名称")
    private String provinceNameEn;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    private Integer cityId;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 名称")
    private String cityName;
    /**
     * 所在城市英文名称
     */
    @ApiModelProperty("所在城市英文名称")
    private String cityNameEn;
    /**
     * 经营地址
     */
    @ApiModelProperty("经营地址")
    private String businessAddress;
    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
    private String postCode;
    /**
     * 公司网址
     */
    @ApiModelProperty("公司网址")
    private String website;
    /**
     * 公司总机
     */
    @ApiModelProperty("公司总机")
    private String telephone;
    /**
     * 证件类型
     */
    @ApiModelProperty("证件类型")
    private Long certificatesType;
    /**
     * 证件号
     */
    @ApiModelProperty("证件号")
    private String certificatesNo;
    /**
     * 税务类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("税务类型")
    private String taxType;
    /**
     * 法人代表
     */
    @ApiModelProperty("法人代表")
    private String legalPerson;
    /**
     * 成立日期
     */
    @ApiModelProperty("成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;
    /**
     * 常用港口
     */
    @ApiModelProperty("常用港口")
    private Long harbours;
    /**
     * 收款条件(字典值 sys_dict_data)
     */
    @ApiModelProperty("收款条件")
    private String collectionTerms;
    /**
     * 收款日期： 收款天数
     */
    @ApiModelProperty("收款日期： 收款天数")
    private Integer collectionDate;
    /**
     * 收款日期：0 上月 1 本月
     */
    @ApiModelProperty("收款日期：取值接口：/dict/data/type/crm_customer_date_collection")
    private Integer month;
    /**
     * 账期 天数
     */
    @ApiModelProperty("账期 天数")
    private Integer paymentDays;
    /**
     * 信用额度
     */
    @ApiModelProperty("信用额度")
    private BigDecimal creditLine;
    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ApiModelProperty("关注产品(此处非具体产品) 多个逗号分隔")
    private String focusProduct;
    /**
     * 公司简介
     */
    @ApiModelProperty("公司简介")
    private String companyProfile;
    /**
     * 经营范围
     */
    @ApiModelProperty("经营范围")
    private String businessScope;
    /**
     * 客户备注
     */
    @ApiModelProperty("客户备注")
    private String remarks;

    public String getLangCountryName(String lang) {
        if (LangEnum.localLanguage(lang)) {
            return this.countryName;
        } else {
            return this.countryNameEn;
        }
    }
    public String getLangRegionName(String lang) {
        if (LangEnum.localLanguage(lang)) {
            return this.regionName;
        } else {
            return this.regionNameEn;
        }
    }

    public String getLangProvinceName(String lang) {
        if (LangEnum.localLanguage(lang)) {
            return this.provinceName;
        } else {
            return this.provinceNameEn;
        }
    }

    public String getLangCityName(String lang) {
        if (LangEnum.localLanguage(lang)) {
            return this.cityName;
        } else {
            return this.cityNameEn;
        }
    }
}
