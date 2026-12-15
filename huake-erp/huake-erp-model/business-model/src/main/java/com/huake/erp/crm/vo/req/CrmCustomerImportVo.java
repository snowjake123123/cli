package com.huake.erp.crm.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 客户基本信息添加
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Getter
@Setter
public class CrmCustomerImportVo implements Serializable {

    @ExcelProperty(value = "客户编码", index = 0)
    private String customerCode;

    @ExcelProperty(value = "客户名称", index = 1)
    private String customerName;

    @ExcelProperty(value = "客户简称", index = 2)
    private String customerShortName;

    /**
     * 成交状态label
     */
    @ExcelProperty(value = "成交状态", index = 3)
    private String dealStatusText;

    /**
     * 成交状态code
     */
    @ExcelIgnore
    private String dealStatus;

    /**
     * 跟进状态label
     */
    @ExcelProperty(value = "跟进状态", index = 4)
    private String traceStatusText;

    /**
     * 跟进状态code
     */
    @ExcelIgnore
    private String traceStatus;

    /**
     * 分管人工号
     */
    @ExcelProperty(value = "分管人工号", index = 5)
    private String chargeUser;

    /**
     * 分管人ID
     */
    @ExcelIgnore
    private List<Long> chargeUserIds;

    /**
     * 所属国家名称
     */
    @ExcelProperty(value = "国家", index = 6)
    private String countryName;

    /**
     * 所属国家ID
     */
    @ExcelIgnore
    private Integer countryId;

    /**
     * 经营地址
     */
    @ExcelProperty(value = "经营地址", index = 7)
    private String businessAddress;

    /**
     * 邮政编码
     */
    @ExcelProperty(value = "邮政编码", index = 8)
    private String postCode;

    /**
     * 公司网址
     */
    @ExcelProperty(value = "公司网址", index = 9)
    private String website;

    /**
     * 证件类型
     */
    @ExcelProperty(value = "证件类型", index = 10)
    private String certificatesTypeText;

    /**
     * 证件类型
     */
    @ExcelIgnore
    private Long certificatesType;

    /**
     * 证件号
     */
    @ExcelProperty(value = "证件号", index = 11)
    private String certificatesNo;

    /**
     * 收款条件(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "收款条件", index = 12)
    private String collectionTermsText;

    /**
     * 收款条件(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private String collectionTerms;

    /**
     * 收款日期：收款天数 每月（）日
     */
    @ExcelProperty(value = {"收款日期", "每月（）日"}, index = 13)
    private String collectionDateText;

    /**
     * 收款日期：收款天数 每月（）日
     */
    @ExcelIgnore
    private Integer collectionDate;

    /**
     * 收款日期: 所付款项：0 上月 1 本月
     */
    @ExcelProperty(value = {"收款日期", "所付款项"}, index = 14)
    private String monthText;

    /**
     * 收款日期: 所付款项：0 上月 1 本月
     */
    @ExcelIgnore
    private Integer month;

    /**
     * 账期 天数
     */
    @ExcelProperty(value = "账期（天）", index = 15)
    private String paymentDaysText;

    /**
     * 账期 天数
     */
    @ExcelIgnore
    private Integer paymentDays;

    /**
     * 信用额度
     */
    @ExcelProperty(value = "信用额度", index = 16)
    private String creditLineText;

    /**
     * 信用额度
     */
    @ExcelIgnore
    private BigDecimal creditLine;

    /**
     * 客户来源
     */
    @ExcelProperty(value = "客户来源", index = 17)
    private String customerSource;

    /**
     * 客户来源
     */
    @ExcelIgnore
    private Long customerSourceId;

    /**
     * 客户等级
     */
    @ExcelProperty(value = "客户等级", index = 18)
    private String customerLevel;

    /**
     * 客户等级
     */
    @ExcelIgnore
    private Integer customerLevelInt;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "客户类型", index = 19)
    private String customerTypeNameText;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private String customerTypeName;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "业务类型", index = 20)
    private String businessTypeText;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private Long businessType;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ExcelProperty(value = "关注产品", index = 21)
    private String focusProduct;

    /**
     * 主营行业 根据主营行业表主键后续进行修改
     */
    @ExcelProperty(value = "主营行业", index = 22)
    private String industryName;

    /**
     * 主营行业 根据主营行业表主键后续进行修改
     */
    @ExcelIgnore
    private List<Long> industryIds;
}
