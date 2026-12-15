package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 订单金额、实收金额返回结果内部类集合
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaInternalVo", description = "订单金额、实收金额返回结果内部类集合")
public class SaleQuotaInternalVo {
    @Data
    public static class SaleCount {
        private Long orderId;
        private Long pdId;
        private BigDecimal count;
    }

    @Data
    public static class SaleUnitPrice {
        private Long orderId;
        private Long pdId;
        private BigDecimal unitPrice;
    }

    @Data
    public static class DeptSaleAmount {
        private Long deptId;
        private BigDecimal saleAmount;
    }

    @Data
    public static class DeptMonthSaleAmount {
        private Long deptId;
        private Integer month;
        private BigDecimal saleAmount;
    }

    @Data
    public static class UserMonthSaleAmount {
        private Long userId;
        private Long deptId;
        private Integer month;
        private BigDecimal saleAmount;
    }

    @Data
    public static class DeptReceivedAmount {
        private Long deptId;
        private Long userId;
        private Integer year;
        private Integer month;
        private BigDecimal receivedAmount;
    }

    @Data
    public static class YearMonthQuota {
        private Integer year;
        private Integer month;
        private Long deptId;
        private BigDecimal performanceQuota;
        private BigDecimal challengeQuota;
    }

    @Data
    public static class QuarterData {
        private Integer year;
        private Integer quarter;
        private Long deptId;
        private BigDecimal performanceQuota;
        private BigDecimal receivedAmount;
    }

    @Data
    public static class UserMonthQuota {
        private Integer month;
        private Long userId;
        private Long deptId;
        private BigDecimal performanceQuota;
        private BigDecimal challengeQuota;
        private BigDecimal unassignedQuota;
    }

    @Data
    public static class YearMonthReceivedAmount {
        private Integer year;
        private Integer month;
        private BigDecimal receivedAmount;
    }
}
