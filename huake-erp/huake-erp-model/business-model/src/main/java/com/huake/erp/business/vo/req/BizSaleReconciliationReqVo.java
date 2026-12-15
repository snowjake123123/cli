package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 销售业务对账查询参数VO
 *
 * @author xiaokang
 * @since 2025-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售业务对账查询参数VO")
public class BizSaleReconciliationReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 3070408399495131624L;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("时间类型 1-单据日期 2-到账日期")
    private Integer timeType = 1;

    @ApiModelProperty(value = "订单类型集合")
    private List<Integer> orderTypeList = new ArrayList<>();

    @ApiModelProperty(value = "供货类型集合")
    private List<Integer> supplyOrderTypeList = new ArrayList<>();

    @ApiModelProperty(value = "销售类型集合：1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private List<Integer> saleTypeList;

    @ApiModelProperty(value = "是否含税 0 否 1 是")
    private Boolean tax;

    @ApiModelProperty(value = "是否报关 0 否 1 是 2空")
    private List<Integer> declareCustomsList;

    @ApiModelProperty(value = "订单状态集合")
    private List<Integer> saleOrderStatusList = new ArrayList<>();

    @ApiModelProperty(value = "收款账户集合")
    private List<Long> receiptAccountIdList = new ArrayList<>();

    @ApiModelProperty(value = "费用单据类型集合 26-付款申请单 44-费用报销单")
    private List<Integer> expenseOrderTypeList = new ArrayList<>();

    @ApiModelProperty(value = "销售部门集合")
    private List<Long> deptIds = new ArrayList<>();

    @ApiModelProperty(value = "制单人集合")
    private List<Long> creators = new ArrayList<>();

    @ApiModelProperty(value = "币别id集合")
    private List<Long> currencyIds = new ArrayList<>();

    @ApiModelProperty("认领人id集合")
    private List<Long> claimantIds = new ArrayList<>();

    @ApiModelProperty("到账类型 1-全款 2-非全款")
    private Integer isFullReceipt;

    @ApiModelProperty(value = "结汇总金额与到账人民币金额误差范围下限 固定值", hidden = true)
    private BigDecimal claimRangeFloor = new BigDecimal("0.97");
}
