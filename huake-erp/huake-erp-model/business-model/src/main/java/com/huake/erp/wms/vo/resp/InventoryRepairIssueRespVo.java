package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 库存补修对象的结构化问题和来源对比。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修对象的结构化问题和来源对比。")
public class InventoryRepairIssueRespVo {
    /**
     * 问题分类错误码。
     */
    @ApiModelProperty("问题分类错误码。")
    private String code;

    /**
     * 直接证据来源记录ID；无法唯一定位时为空。
     */
    @ApiModelProperty("直接证据来源记录ID；无法唯一定位时为空。")
    private Long sourceId;

    /**
     * 冲突或缺失的字段名。
     */
    @ApiModelProperty("冲突或缺失的字段名。")
    private String field;

    /**
     * 当前目标记录的字段值，可为数字、字符串、对象或空值。
     */
    @ApiModelProperty("当前目标记录的字段值，可为数字、字符串、对象或空值。")
    private Object targetValue;

    /**
     * 权威来源证据的字段值，可为数字、字符串、对象或空值。
     */
    @ApiModelProperty("权威来源证据的字段值，可为数字、字符串、对象或空值。")
    private Object sourceValue;

    /**
     * 该项问题的后续处理建议；不代表允许自动猜测补数。
     */
    @ApiModelProperty("该项问题的后续处理建议；不代表允许自动猜测补数。")
    private String suggestion;

}
