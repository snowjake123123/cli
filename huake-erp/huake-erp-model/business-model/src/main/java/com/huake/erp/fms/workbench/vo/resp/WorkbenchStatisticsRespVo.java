package com.huake.erp.fms.workbench.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 退税工作台月度统计卡响应（5 张统计卡，金额千分位 2 位，R-25/表 4-7）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "WorkbenchStatisticsRespVo", description = "退税工作台月度统计卡响应")
public class WorkbenchStatisticsRespVo {

    @ApiModelProperty("待配单：匹配状态未匹配(0)或部分匹配(1)的电子报关单")
    private CardItem waitMatch;

    @ApiModelProperty("已配单：匹配状态全部匹配(2)的电子报关单")
    private CardItem matched;

    @ApiModelProperty("已申报：申报状态全部申报(2)的电子报关单，辅助金额为预估退税额合计(CNY)")
    private CardItem declared;

    @ApiModelProperty("已退税：关联退税申报单到账状态全部到账，辅助金额为退税到账金额合计(CNY)")
    private CardItem refunded;

    @ApiModelProperty("备案完成率：备案进度 8/8 的票数占总票数百分比")
    private RateItem filingRate;

    /**
     * 统计卡条目。
     */
    @Getter
    @Setter
    public static class CardItem {

        @ApiModelProperty("单据数量")
        private Integer count;

        @ApiModelProperty("辅助金额，千分位 2 位字符串，如 36,400.00；CNY 卡带 ¥ 前缀")
        private String amount;
    }

    /**
     * 备案完成率条目。
     */
    @Getter
    @Setter
    public static class RateItem {

        @ApiModelProperty("备案完成票数（备案进度 8/8）")
        private Integer completed;

        @ApiModelProperty("备案库总票数")
        private Integer total;

        @ApiModelProperty("完成率整数百分比，总票数 0 时为 0")
        private Integer rate;
    }
}
