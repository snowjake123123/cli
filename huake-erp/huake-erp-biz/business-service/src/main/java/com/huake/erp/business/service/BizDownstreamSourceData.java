package com.huake.erp.business.service;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 生产或委外源单的生成数据快照。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Getter
public class BizDownstreamSourceData {

    private final Integer type;
    private final Long id;
    private final String code;
    private final Integer status;
    private final Long deptId;
    private final String deptName;
    private final Date deliveryDate;
    private final Boolean frozen;
    private final Long preparedBy;
    private final Integer flowStatus;
    private final Long supplierId;
    private final String supplierName;

    @Setter
    private List<BizDownstreamMaterialData> materials = List.of();
    @Setter
    private Map<Long, BigDecimal> materialStocks = Map.of();

    /**
     * 创建源单快照。
     *
     * @param type         源单类型
     * @param id           源单主键
     * @param code         源单编号
     * @param status       单据状态
     * @param deptName     生产或委外部门
     * @param deliveryDate 预计交货日期
     * @param frozen       是否冻结
     * @param preparedBy   制单人
     * @param flowStatus   审核状态
     * @param supplierId   源单供应商
     * @param supplierName 源单供应商名称
     */
    public BizDownstreamSourceData(Integer type, Long id, String code, Integer status, Long deptId, String deptName,
                                   Date deliveryDate, Boolean frozen, Long preparedBy, Integer flowStatus,
                                   Long supplierId, String supplierName) {
        this.type = type;
        this.id = id;
        this.code = code;
        this.status = status;
        this.deptId = deptId;
        this.deptName = deptName;
        this.deliveryDate = deliveryDate;
        this.frozen = frozen;
        this.preparedBy = preparedBy;
        this.flowStatus = flowStatus;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
    }
}
