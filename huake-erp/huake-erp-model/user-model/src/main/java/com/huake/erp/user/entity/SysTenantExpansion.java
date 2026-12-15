package com.huake.erp.user.entity;


import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 租户信息表(SysTenant)实体类
 *
 * @author sunxk
 * @since 2023-01-04
 */

@Getter
@Setter
@ToString(callSuper = true)
public class SysTenantExpansion implements Serializable {

    private static final long serialVersionUID = -45810409186823487L;
    @TableId
    private Long tenantId;
    private Long pvId;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expirationTime;
    private Integer orgCount;
    private Integer userCount;
    private Integer userThresholds;
    private Integer onlineNum;
    private Integer deployType;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deployDate;
    private String publicNetworkIp;
    private String loginSite;
    private String softwareVersion;
    @JsonFormat(pattern = "yyyy-MM-dd hh:mm:ss", timezone = "GMT+8")
    private Date databaseClearingTime;
    private BigDecimal initialCapacityGb;
    private BigDecimal usedCapacityMb;
    private BigDecimal dbCapacityMb;
    private BigDecimal fileCapacityMb;
}

