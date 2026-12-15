package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * 出口订单分析表顶部数据返回
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizOrderStatisticTopRespVo implements Serializable {

    @ApiModelProperty("订单总额(人民币)")
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @ApiModelProperty("同比订单总额(人民币)")
    @JsonIgnore
    private BigDecimal totalAmountYear;

    @ApiModelProperty("环比订单总额(人民币)")
    @JsonIgnore
    private BigDecimal totalAmountChain;

    @ApiModelProperty("同比订单总额增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAmountYearRate;

    @ApiModelProperty("环比订单总额增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAmountChainRate;

    @ApiModelProperty("订单数量")
    private Integer orderCount = NumberConstants.ZERO;

    @ApiModelProperty("同比订单数量")
    @JsonIgnore
    private Integer orderCountYear = NumberConstants.ZERO;

    @ApiModelProperty("环比订单数量")
    @JsonIgnore
    private Integer orderCountChain = NumberConstants.ZERO;

    @ApiModelProperty("同比订单数量增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderCountYearRate;

    @ApiModelProperty("环比订单数量增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderCountChainRate;

    @ApiModelProperty("待收款订单总额(人民币)")
    private BigDecimal pendingCollectionAmount = BigDecimal.ZERO;

    @ApiModelProperty("同比待收款订单总额(人民币)")
    @JsonIgnore
    private BigDecimal pendingCollectionYearAmount;

    @ApiModelProperty("环比待收款订单总额(人民币)")
    @JsonIgnore
    private BigDecimal pendingCollectionChainAmount;

    @ApiModelProperty("同比待收款订单总额增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal pendingCollectionAmountYearRate;

    @ApiModelProperty("环比待收款订单总额增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal pendingCollectionAmountChainRate;

    @ApiModelProperty("成交客户数")
    private Integer customerCount = NumberConstants.ZERO;

    @ApiModelProperty("成交客户ID集合")
    @JsonIgnore
    private Set<Long> customerIds;

    @ApiModelProperty("同比成交客户数")
    @JsonIgnore
    private Integer customerCountYear;

    @ApiModelProperty("同比成交客户数")
    @JsonIgnore
    private Set<Long> customerYearIds;

    @ApiModelProperty("环比成交客户数")
    @JsonIgnore
    private Integer customerCountChain;

    @ApiModelProperty("环比成交客户数")
    @JsonIgnore
    private Set<Long> customerChainIds = new HashSet<>();

    @ApiModelProperty("同比成交客户数增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal customerCountYearRate;

    @ApiModelProperty("环比成交客户数增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal customerCountChainRate;

    @ApiModelProperty("平均客单价")
    private BigDecimal averageCustomerPrice = BigDecimal.ZERO;

    @ApiModelProperty("同比平均客单价")
    @JsonIgnore
    private BigDecimal averageCustomerPriceYear;

    @ApiModelProperty("环比平均客单价")
    @JsonIgnore
    private BigDecimal averageCustomerPriceChain;

    @ApiModelProperty("同比平均客单价增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageCustomerPriceYearRate;

    @ApiModelProperty("环比平均客单价增长率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageCustomerPriceChainRate;

    /**
     * 添加客户数
     *
     * @param customerId 客户id
     */
    public void addCustomerIds(Long customerId) {
        if (customerIds == null) {
            customerIds = new HashSet<>();
        }
        customerIds.add(customerId);
    }

    /**
     * 添加同比客户数
     *
     * @param customerId 客户id
     */
    public void addCustomerYearIds(Long customerId) {
        if (customerYearIds == null) {
            customerYearIds = new HashSet<>();
        }
        customerYearIds.add(customerId);
    }

    /**
     * 添加环比客户数
     *
     * @param customerId 客户id
     */
    public void addCustomerChainIds(Long customerId) {
        if (customerChainIds == null) {
            customerChainIds = new HashSet<>();
        }
        customerChainIds.add(customerId);
    }

}
