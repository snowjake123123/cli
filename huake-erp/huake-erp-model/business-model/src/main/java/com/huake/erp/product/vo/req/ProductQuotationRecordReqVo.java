package com.huake.erp.product.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 产品档案报价记录分页查询实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "产品档案报价记录分页查询实体类")
public class ProductQuotationRecordReqVo extends PageVO {

    private static final long serialVersionUID = 3300709489938003496L;

    @ApiModelProperty(value = "产品id")
    private Long productId;


    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "高级搜索")
    private AdvancedSearch searchCriteria;

    /**
     * 高级搜索内部类
     *
     * @author jiangzc
     * @since 2023-03-14
     */
    @Getter
    @Setter
    @ApiModel("报价记录高级搜索内部类")
    public static class AdvancedSearch implements Serializable {
        private static final long serialVersionUID = 7687732726110497865L;
        /**
         * 单据日期
         */
        @ApiModelProperty("单据日期")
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
        private String quotationDeptName;
        /**
         * 报价人
         */
        @ApiModelProperty("报价人")
        private String createName;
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

        public String getQuotationDeptName() {
            return CharSequenceUtil.trim(quotationDeptName);
        }

        public String getCreateName() {
            return CharSequenceUtil.trim(createName);
        }
    }

}
