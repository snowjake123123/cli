package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 业务端"我的订单-已购服务"分页查询条件。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SrvMyOrderReqVO", description = "我的订单分页查询条件")
public class SrvMyOrderReqVO extends PageVO {

    /**
     * 服务类型（可多选）:1版本套餐 2功能模块 3资源增购（2026-09-07 由单选改多选，口径同管理端 /page）
     */
    @ApiModelProperty("服务类型（可多选）:1版本套餐 2功能模块 3资源增购")
    private List<Integer> serviceType;

    /**
     * 付款方式（可多选）:1对公转账 2微信支付 3支付宝 0无（2026-09-07 由单选改多选，口径同管理端 /page）
     */
    @ApiModelProperty("付款方式（可多选）:1对公转账 2微信支付 3支付宝 0无")
    private List<Integer> payMethod;

    /**
     * 订单时间范围-起（含，对应订单提交完成时间，格式 yyyy-MM-dd）
     */
    @ApiModelProperty("订单时间范围-起（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 订单时间范围-止（含，止日整天生效，格式 yyyy-MM-dd）
     */
    @ApiModelProperty("订单时间范围-止（yyyy-MM-dd，整天包含）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
}
