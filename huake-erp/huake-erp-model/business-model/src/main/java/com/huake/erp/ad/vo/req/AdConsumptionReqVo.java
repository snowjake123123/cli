package com.huake.erp.ad.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 消费台账请求VO（查询 + 保存共用）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("消费台账请求参数")
public class AdConsumptionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("记录ID（编辑时必传）")
    private Long consumptionId;

    @ApiModelProperty("渠道ID（历史兼容，可能为空）")
    private Long channelId;

    @ApiModelProperty("渠道名称（主关联字段，取自客户来源辅助资料）")
    private String channelName;

    @ApiModelProperty("店铺账号ID（同渠道多店铺时区分数据）")
    private String shopAccountId;

    @ApiModelProperty("关联申请ID")
    private Long applyId;

    @ApiModelProperty("统计年份")
    private Integer statYear;

    @ApiModelProperty("统计月份（1-12）")
    private Integer statMonth;

    @ApiModelProperty("展现量")
    private Long impressions;

    @ApiModelProperty("点击量")
    private Long clicks;

    @ApiModelProperty("询盘量")
    private Integer inquiryCount;

    @ApiModelProperty("新增线索数（实时统计，支持修改）")
    private Integer newLeadCount;

    @ApiModelProperty("新增客户数（实时统计，支持修改）")
    private Integer newCustomerCount;

    @ApiModelProperty("新增联系人数（实时统计，支持修改）")
    private Integer newContactCount;

    @ApiModelProperty("实际消耗金额（手动填写）")
    private BigDecimal actualConsumption;

    @ApiModelProperty("备注")
    private String remark;
}
