package com.huake.erp.business.vo.req;

import cn.hutool.core.date.DateTime;
import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单利润报表统计参数")
public class BizSaleProfitStatisticSumReq extends PermissionParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1277962276226902286L;

    @ApiModelProperty("时间搜索类型: 0 订单日期，1 出库日期， 2付款日期， 3收款日期")
    private Integer timeSearchType;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("被选中的内销订单id列表")
    private List<Long> selectedDomesticOrderIds;

    @ApiModelProperty("被选中的出口订单id列表")
    private List<Long> selectedExportOrderIds;

    public BizSaleProfitStatisticSumReq() {
    }

    public BizSaleProfitStatisticSumReq(DateTime offsetMonthStartTime, DateTime offsetMonthEndTime, Long orgId) {
        this.startTime = offsetMonthStartTime.toJdkDate();
        this.endTime = offsetMonthEndTime.toJdkDate();
        this.orgId = orgId;
    }
}
