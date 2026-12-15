package com.huake.erp.report.vo.resp.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 供货商统计概览。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商统计概览")
public class SupplierOverviewRespVo extends SupplierSummaryRespVo {

    private static final long serialVersionUID = 1L;

    /**
     * 供货商启用的默认业务联系人名称，保留全部匹配记录。
     */
    @ApiModelProperty("供货商启用的默认业务联系人名称，保留全部匹配记录")
    private List<String> businessContacts;

    /**
     * 统计开始日期，东八区 yyyy-MM-dd。
     */
    @ApiModelProperty("统计开始日期，东八区 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 统计结束日期，东八区 yyyy-MM-dd。
     */
    @ApiModelProperty("统计结束日期，东八区 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
}
