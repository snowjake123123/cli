package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 售后服务单-列表查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizAfterSalesOrderListResp", description = "售后服务单-列表查询条件")
public class BizAfterSalesOrderListReq extends PageVO {
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "单据开始日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "单据结束日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中 3-已完成", notes = "1-未完成 3-已完成")
    private List<Integer> billStatusList;

    @ApiModelProperty(value = "发货状态: 0 空 1 未生成 2 未发货 3 部分发货 4 已发货")
    private List<Integer> shippingStatusList;

    @ApiModelProperty(value = "退货状态: 0 空 1 未生成 2 未入库 3 部分入库 4 已入库")
    private List<Integer> returnStatusList;

    @ApiModelProperty(value = "退款状态: 0 空 1 未生成 2 未付款 4 已付款 ")
    private List<Integer> refundStatusList;

    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private List<Integer> flowStateList;

    @ApiModelProperty(value = "当前登录用户id")
    private Long currentUserId;
}
