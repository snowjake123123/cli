package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 电商订单分页查询入参
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizEcommerceOrderPageReqVo", description = "电商订单分页查询入参")
public class BizEcommerceOrderPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    @ApiModelProperty(value = "单据日期排序标记,0 降序 1 升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "提交日期排序标记,0 降序 1 升序")
    private Integer submitDateSortMark;


    @ApiModelProperty(value = "交货日期排序标记，0 降序 1 升序")
    private Integer deliveryDateSortMark;

    @ApiModelProperty(value = "本位币金额排序标记，0 降序 1 升序")
    private Integer baseCurrencyTotalOrderAmountMark;

    @ApiModelProperty(value = "创建时间排序标记，0 降序 1 升序")
    private Integer createTimeSortMark;

    @ApiModelProperty(value = "查询范围 1-我的订单 2-团队订单")
    private Integer permissionScope;

    @ApiModelProperty(value = "当前操作人", hidden = true)
    private Long userId;

    @ApiModelProperty("单据状态")
    private List<Integer> orderStatuses;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStateList;

    @ApiModelProperty(value = "赠品信息 0-纯赠品 1-含赠品 2-无赠品")
    private List<Integer> giftTypes;

    @ApiModelProperty("制单人id集合")
    private List<Long> preparedByList;

    @ApiModelProperty("创建人id集合")
    private List<Long> createByList;

    @ApiModelProperty("协作人id集合")
    private List<Long> cooperationByList;

    @ApiModelProperty("销售部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty("订单类型集合")
    private List<Integer> orderTypes;

    @ApiModelProperty("收款状态集合")
    private List<Integer> receiptStatuses;

    @ApiModelProperty("出库状态集合 0-未出库 1-部分出库 2-已出库")
    private List<Integer> outboundStatuses;

    @ApiModelProperty("高级搜索")
    private BizEcommerceOrderPageAdvancedReqVo advanced;
}
