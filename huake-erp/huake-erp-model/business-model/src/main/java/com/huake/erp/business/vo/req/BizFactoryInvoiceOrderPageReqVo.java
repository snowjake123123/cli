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
 * 工厂发货单查询列表参数实体类
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("工厂发货单查询列表参数实体类")
public class BizFactoryInvoiceOrderPageReqVo extends PageVO {

    @Serial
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

    @ApiModelProperty(value = "创建id列表")
    private List<Long> creatorIds;

    @ApiModelProperty(value = "接收人id列表")
    private List<Long> recipientIds;

    @ApiModelProperty(value = "制单人id列表")
    private List<Long> preparedBys;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(value = "协作人id列表")
    private List<Long> cooperationBys;

    @ApiModelProperty(value = "供货商分管人漏斗")
    private List<Long> chargeUserIdList;

    @ApiModelProperty(value = "审批状态漏斗")
    private List<Integer> flowStateList;

    @ApiModelProperty(hidden = true)
    private Boolean nullChargeUser;

    @ApiModelProperty(value = "创建时间排序标记 0:降序，1:升序")
    private Integer createTimeSort;

    @ApiModelProperty(hidden = true)
    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "源单类型")
    private List<String> purchaseTypeName;
}
