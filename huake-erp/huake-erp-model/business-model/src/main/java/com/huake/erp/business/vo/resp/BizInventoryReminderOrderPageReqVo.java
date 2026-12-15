package com.huake.erp.business.vo.resp;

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
 * 入库提醒单查询列表参数实体类
 *
 * @author
 * @since 2025-04-09
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("入库提醒单查询列表参数实体类")
public class BizInventoryReminderOrderPageReqVo extends PageVO {

    private static final long serialVersionUID = 6484214261690615939L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成 ")
    private List<Integer> statusList;

    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成 ")
    private Integer tab;

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "预计到货日期排序标记, 0:降序，1:升序")
    private Integer expectArrivalTimeSortMark;

    @ApiModelProperty(value = "制单人id列表")
    private List<Long> creatorIds;

    @ApiModelProperty(value = "接收人id列表")
    private List<Long> recipientIds;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(hidden = true)
    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "源单类型")
    private List<String> purchaseTypeName;

    @ApiModelProperty(value = "承运商carrierIds")
    private List<Long> carrierIds;

    //入库提醒单ids
    private List<Long> noticeIds;

    @ApiModelProperty(value = "制单人漏斗")
    private List<Long> preparedList;

    @ApiModelProperty(value = "协作人漏斗")
    private List<Long> cooperationList;

    @ApiModelProperty(value = "供货商分管人漏斗")
    private List<Long> chargeUserIdList;

    @ApiModelProperty(hidden = true)
    private Boolean nullChargeUser;

    @ApiModelProperty(value = "创建时间排序标记 0:降序，1:升序")
    private Integer createTimeSort;
}
