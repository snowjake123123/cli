package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 订单交易信息表新增实体类
 *
 * @author jiangzc
 * @since 2023-03-06
 */

@Getter
@Setter
@ApiModel("订单交易信息表新增实体类")
public class BizDomesticOrderTradeAdd {

    @ApiModelProperty(value = "主键id")
    private Long tradeId;

    @ApiModelProperty(value = "订单id")
    private Long orderId;

    @ApiModelProperty(value = "订单条款id", notes = "默认值为空，调业务资料的订单条款")
    private Long clauseId;

    @ApiModelProperty(value = "订单条款名称")
    private String clauseName;

    @ApiModelProperty(value = "交货日期类型", notes = "0:指定日期 1:预付款到帐 2:尾款到账")
    private Integer deliveryDateType;

    @ApiModelProperty(value = "交货日期", notes = "指定日期有此参数")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(value = "天数", notes = "预付款、尾账到款 有此参数")
    private Integer day;

    @ApiModelProperty(value = "条款内容", notes = "根据所选的订单条款自动获取数据")
    private String clauseContent;

    @ApiModelProperty(value = "补充条款内容", notes = "预留三行编辑区，补充条款内容不为空的情况下，需要进入订单审核流")
    private String replenishClauseContent;

}
