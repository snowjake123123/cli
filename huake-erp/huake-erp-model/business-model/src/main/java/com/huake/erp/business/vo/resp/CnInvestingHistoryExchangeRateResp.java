package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-18
 */
@Data
public class CnInvestingHistoryExchangeRateResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 113681973374674681L;

    @ApiModelProperty(value = "数据列表")
    private List<DataItem> data;

    @ApiModelProperty(value = "汇总信息")
    private Summary summary;

    @Data
    public static class DataItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 4217150522619135003L;
        @ApiModelProperty(value = "方向颜色")
        private String directionColor;

        @ApiModelProperty(value = "显示日期")
        private String rowDate;

        @ApiModelProperty(value = "原始时间戳")
        private long rowDateRaw;

        @ApiModelProperty(value = "时间戳日期格式")
        private String rowDateTimestamp;

        @ApiModelProperty(value = "最新收盘价")
        private String lastClose;

        @ApiModelProperty(value = "开盘价")
        private String lastOpen;

        @ApiModelProperty(value = "最高价")
        private String lastMax;

        @ApiModelProperty(value = "最低价")
        private String lastMin;

        @ApiModelProperty(value = "交易量")
        private String volume;

        @ApiModelProperty(value = "原始交易量")
        private int volumeRaw;

        @ApiModelProperty(value = "原始最新收盘价")
        private String lastCloseRaw;

        @ApiModelProperty(value = "原始开盘价")
        private String lastOpenRaw;

        @ApiModelProperty(value = "原始最高价")
        private String lastMaxRaw;

        @ApiModelProperty(value = "原始最低价")
        private String lastMinRaw;

        @ApiModelProperty(value = "变动百分比")
        private String changePercent;

        @ApiModelProperty(value = "原始变动百分比")
        private double changePercentRaw;
    }

    @Data
    public static class Summary implements Serializable {
        @Serial
        private static final long serialVersionUID = -5333267057964137219L;
        @ApiModelProperty(value = "最高收盘价")
        private String lastHighest;

        @ApiModelProperty(value = "最低收盘价")
        private String lastLowest;

        @ApiModelProperty(value = "收盘价差额")
        private String lastDifference;

        @ApiModelProperty(value = "平均收盘价")
        private String lastAvarageTotal;

        @ApiModelProperty(value = "收盘价变动百分比")
        private String lastChangePercent;
    }


}
