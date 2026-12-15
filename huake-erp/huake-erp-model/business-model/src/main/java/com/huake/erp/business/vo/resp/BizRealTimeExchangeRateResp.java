package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-18
 */
@Getter
@Setter
@ToString
public class BizRealTimeExchangeRateResp {


    @ApiModelProperty(value = "头部信息")
    private Head head;

    @ApiModelProperty(value = "数据信息")
    private Data data;

    @ApiModelProperty(value = "记录列表")
    private List<Record> records;

    @Getter
    @Setter
    @ToString
    public static class Head {
        @ApiModelProperty(value = "版本号")
        private String version;

        @ApiModelProperty(value = "提供者")
        private String provider;

        @ApiModelProperty(value = "请求码")
        private String reqCode;

        @ApiModelProperty(value = "响应码")
        private String repCode;

        @ApiModelProperty(value = "响应消息")
        private String repMessage;

        @ApiModelProperty(value = "时间戳")
        private long ts;

        @ApiModelProperty(value = "生产者")
        private String producer;
    }

    @Getter
    @Setter
    @ToString
    public static class Data {
        @ApiModelProperty(value = "英文显示日期")
        private String showDateEN;

        @ApiModelProperty(value = "开关标志")
        private String switchFlag;

        @ApiModelProperty(value = "中文显示日期")
        private String showDateCN;
    }

    @Getter
    @Setter
    @ToString
    public static class Record {
        @ApiModelProperty(value = "买入价格")
        private String bidPrc;

        @ApiModelProperty(value = "卖出价格")
        private String askPrc;

        @ApiModelProperty(value = "中间价")
        private String midprice;

        @ApiModelProperty(value = "时间")
        private String time;

        @ApiModelProperty(value = "货币对")
        private String ccyPair;
    }
}
