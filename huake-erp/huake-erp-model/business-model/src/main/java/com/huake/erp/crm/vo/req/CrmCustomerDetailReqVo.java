package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.Digits;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 客户详细信息表
 *
 * @author heyangyang
 * @since 2022-11-30
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmCustomerDetailVo", description = "客户信息表新增实体类")
public class CrmCustomerDetailReqVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty("客户详情主键id")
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
     * 所属国家id
     */
    @ApiModelProperty("所属国家id")
    private Long countryId;

    /**
     * 所属国家名称
     */
    @ApiModelProperty("所属国家名称")
    private String countryName;
    /**
     * 所属国家英文名称
     */
    @ApiModelProperty("所属国家英文名称")
    private String countryNameEn;

    /**
     * 所属省份|所在州id
     */
    @ApiModelProperty("所属省份|所在州id")
    private Integer provinceId;

    /**
     * 所属省份|所在州名称
     */
    @ApiModelProperty("所属省份|所在州名称")
    private String provinceName;
    /**
     * 所属省份|所在州英文名称
     */
    @ApiModelProperty("所属省份|所在州英文名称")
    private String provinceNameEn;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市")
    private Integer cityId;

    /**
     * 所在城市名称
     */
    @ApiModelProperty("所在城市名称")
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
    @Size(max = 1028, message = "{Size.CrmCustomerDetailReqVo.businessAddress}")
    private String businessAddress;

    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
    @Size(max = 32, message = "{Size.CrmCustomerDetailReqVo.postCode}")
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
    @Size(max = 32, message = "{Size.CrmCustomerDetailReqVo.telephone}")
    private String telephone;

    /**
     * 证件类型
     */
    @ApiModelProperty("证件类型 先不输入值，后期需要提供接口")
    private Long certificatesType;

    /**
     * 证件号
     */
    @ApiModelProperty("证件号")
    @Size(max = 64, message = "{Size.CrmCustomerDetailReqVo.certificatesNo}")
    private String certificatesNo;

    /**
     * 税务类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("税务类型必填 取值接口:/dict/data/type/crm_tax_type")
    @Size(max = 128, message = "{Size.CrmCustomerDetailReqVo.taxType}")
    private String taxType;

    /**
     * 法人代表
     */
    @ApiModelProperty("法人代表")
    @Size(max = 64, message = "{Size.CrmCustomerDetailReqVo.legalPerson}")
    private String legalPerson;

    /**
     * 成立日期
     */
    @ApiModelProperty("成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    /**
     * 常用港口(字典值 sys_dict_data)
     */
    @ApiModelProperty("常用港口必填 先不输入值，后期需要提供接口")
    private Long harbours;

    /**
     * 收款条件(字典值 sys_dict_data)
     */
    @ApiModelProperty("收款条件 取值接口：/dict/data/type/crm_terms_of_payment")
    @Size(max = 128, message = "{Size.CrmCustomerDetailReqVo.collectionTerms}")
    private String collectionTerms;

    /**
     * 收款日期： 收款天数
     */
    @ApiModelProperty("收款日期 收款天数 0-31 天数")
    @Range(min = 0, max = 31, message = "{Range.CrmCustomerDetailReqVo.collectionDate}")
    private Integer collectionDate;

    /**
     * 收款日期：0 上月 1 本月
     */
    @ApiModelProperty("收款日期：取值接口：/dict/data/type/crm_customer_date_collection")
    @Range(min = 0, max = 1, message = "{Range.CrmCustomerDetailReqVo.month}")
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
    @Digits(integer = 14, fraction = 7, message = "信用额度必须是最多{integer}位整数和{fraction}位小数的数字")
    private BigDecimal creditLine;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ApiModelProperty("关注产品")
    @Size(max = 512, message = "{Size.CrmCustomerDetailReqVo.focusProduct}")
    private String focusProduct;

    /**
     * 公司简介
     */
    @ApiModelProperty("公司简介")
    @Size(max = 1028, message = "{Size.CrmCustomerDetailReqVo.companyProfile}")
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
    @Size(max = 1028, message = "{Size.CrmCustomerDetailReqVo.remarks}")
    private String remarks;

    /**
     * 主营行业id集合
     */
    @Size(max = 5, message = "{Size.CrmCustomerDetailReqVo.industryIds}")
    @ApiModelProperty(value = "主营行业集合")
    private List<Long> industryIds;

    /**
     * 分割后的公司网址
     */
    private List<String> splitWebsites;

}
