package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单利润报表统计列表入参实体类")
public class BizSaleProfitStatisticPageReq extends PageVO {

    @ApiModelProperty("时间搜索类型: 0 订单日期，1 出库日期， 2付款日期， 3收款日期")
    private Integer timeSearchType;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty(value = "订单类型集合")
    private List<Integer> saleTypes;

    @ApiModelProperty(value = "所属部门集合")
    private List<Long> deptIds;

    @ApiModelProperty(value = "制单人集合")
    private List<Long> creators;

    @ApiModelProperty(value = "出运状态")
    private List<Integer> shipmentStatus;

    @ApiModelProperty(value = "收款状态")
    private List<Integer> receiptStatus;

    @ApiModelProperty(value = "付款状态")
    private List<Integer> paymentStatus;

    @ApiModelProperty("被选中的内销订单id列表")
    private List<Long> selectedDomesticOrderIds;

    @ApiModelProperty("被选中的出口订单id列表")
    private List<Long> selectedExportOrderIds;

}
