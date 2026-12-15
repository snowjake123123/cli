package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 生产任务单查询列表参数实体类
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("生产任务单查询列表参数实体类")
public class BizProductionOrderPageReqVo extends PageVO {

    private static final long serialVersionUID = 7689001545586236538L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "预计交货日期排序标记 0:降序，1:升序")
    private Integer estimatedDeliveryDateSortMark;

    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "源单类型：12内销订单 13出口订单")
    private List<Integer> sourceOrderTypes;

    @ApiModelProperty(value = "审核状态")
    private List<Integer> approvalStatus;

    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatus;

    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    private List<Integer> entryStatus;
    
    @ApiModelProperty(value = "制单人漏斗")
    private List<Long> preparedList;
    
    @ApiModelProperty(value = "协作人漏斗")
    private List<Long> cooperationList;
    
    @ApiModelProperty(value = "创建人漏斗")
    private List<Long> creatorList;
    
    @ApiModelProperty(value = "创建时间排序标记 0:降序，1:升序")
    private Integer createTimeSort;
    
    @ApiModelProperty(value = "生产部门漏斗")
    private List<Long> deptIdList;
    
    @ApiModelProperty(value = "销售单制单人漏斗")
    private List<Long> salePreparedIdList;
    
    @ApiModelProperty(value = "销售类型漏斗: 12-内销订单, 13-出口订单")
    private List<Integer> saleTypeList;
}
