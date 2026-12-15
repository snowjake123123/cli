package com.huake.erp.fms.customsgoods.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单免勾选原件导入识别匹配响应（R-06，同步返回）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsOriginalMatchRespVo", description = "货物报关单免勾选原件导入识别匹配响应")
public class FmsTaxRefundCustomsGoodsOriginalMatchRespVo {

    @ApiModelProperty("原件识别匹配结果列表")
    private List<Item> items;

    @ApiModelProperty("匹配成功份数")
    private Integer successCount;

    @ApiModelProperty("匹配失败份数")
    private Integer failCount;

    /**
     * 原件识别匹配条目。
     */
    @Getter
    @Setter
    public static class Item {

        @ApiModelProperty("原件文件名")
        private String fileName;

        @ApiModelProperty("识别出的报关单号，未识别为 null")
        private String recognizeCustomsNo;

        @ApiModelProperty("是否匹配成功：识别成功且命中库内为 true")
        private Boolean matched;

        @ApiModelProperty("匹配目标：命中票的报关单号，多票号命中取最长匹配")
        private String matchTarget;
    }
}
