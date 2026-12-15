package com.huake.erp.business.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售报价单列表查询高级条件参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-07
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单列表查询高级条件参数实体类")
public class BizQuotationAdvancedVo implements Serializable {
    private static final long serialVersionUID = -4393219430546341067L;

    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String sheetCode;
    /**
     * 报价类型
     */
    @ApiModelProperty("报价类型")
    private Integer quotationType;
    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态: 1 未完成 2 执行中 3 已完成 4 已作废")
    private Integer sheetStatus;
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户国家名称
     */
    @ApiModelProperty("客户国家名称")
    private String countryName;
    /**
     * 报价部门
     */
    @ApiModelProperty("报价部门")
    private Long quotationDeptId;

    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人")
    private Long preparedId;
    
    /**
     * 报价人
     */
    @ApiModelProperty("报价人")
    private String preparedName;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer instanceStatus;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private Long currencyId;

    public String getSheetCode() {
        return CharSequenceUtil.trim(sheetCode);
    }

    public String getCustomerCode() {
        return CharSequenceUtil.trim(customerCode);
    }

    public String getCustomerName() {
        return CharSequenceUtil.trim(customerName);
    }

    public String getCountryName() {
        return CharSequenceUtil.trim(countryName);
    }

    public String getCreateName() {
        return CharSequenceUtil.trim(preparedName);
    }
}
