package com.huake.erp.business.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户分页高级查询条件
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Getter
@Setter
@ApiModel(value = "AdvancedSearchVo", description = "AdvancedSearchVo对象")
public class AdvancedVo implements Serializable {

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String code;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    private String customerName;

    /**
     * 客户国家信息
     */
    @ApiModelProperty(value = "客户国家信息")
    private String customerCountryName;

    /**
     * 销售部门名称
     */
    @ApiModelProperty(value = "销售部门名称")
    private String deptName;

    /**
     * 销售部门id
     */
    @ApiModelProperty(value = "销售部门")
    private Long deptId;

    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人")
    private Long preparedId;
    
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String createName;

    /**
     * 销售方式 1 赊销 2 现销 3 受托代销 4分期收款 5 委托代销
     */
    //@ApiModelProperty(value = "销售方式 1 赊销 2 现销 3 受托代销 4分期收款 5 委托代销")
    //private Integer saleMethod;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    /**
     * 交货日期
     */
    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("产品编码")
    private String productCode;

    @ApiModelProperty("产品中文名称")
    private String productCnName;

    @ApiModelProperty("产品中文型号")
    private String productCnMode;

    public String getCode() {
        return CharSequenceUtil.trim(code);
    }

    public String getCustomerName() {
        return CharSequenceUtil.trim(customerName);
    }

    public String getCustomerCountryName() {
        return CharSequenceUtil.trim(customerCountryName);
    }

    public String getDeptName() {
        return CharSequenceUtil.trim(deptName);
    }

    public String getCreateName() {
        return CharSequenceUtil.trim(createName);
    }

    public String getCurrencyName() {
        return CharSequenceUtil.trim(currencyName);
    }
}
