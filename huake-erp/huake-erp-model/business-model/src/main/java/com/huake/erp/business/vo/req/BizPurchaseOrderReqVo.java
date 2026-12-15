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
import java.util.Set;

/**
 * 采购订单列表查询条件实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-16
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单列表查询条件实体类")
public class BizPurchaseOrderReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -155813875254069247L;

    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private List<Integer> purchaseTypes;

    @ApiModelProperty("单据状态 1:未完成，2：执行中，3：已完成，4：已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty("申请单状态 1未生成，2部分生成，3已生成")
    private Set<Integer> requestStatus;

    @ApiModelProperty("制单人漏斗多选查询")
    private List<Long> preparedByList;
    
    @ApiModelProperty("部门漏斗多选查询")
    private List<Long> deptIds;

    @ApiModelProperty("创建人漏斗多选查询")
    private List<Long> createByList;

    @ApiModelProperty("客户分管人漏斗多选查询")
    private List<Long> chargeUserIdList;

    @ApiModelProperty("协作人漏斗多选查询")
    private List<Long> cooperationByList;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty("审核状态")
    private List<Integer> flowState;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private List<Integer> paymentStatus;

    @ApiModelProperty("入库状态")
    private List<Integer> entryStatus;

    /**
     * 收票状态：1未收票、2部分收票、3已收票、4无需收票。
     */
    @ApiModelProperty("收票状态：1未收票、2部分收票、3已收票、4无需收票")
    private List<Integer> invoiceStatus;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("当前登录用户id")
    private Long userId;

    @ApiModelProperty("单据日期排序标记；0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty("交货日期排序标记；0:降序，1:升序")
    private Integer deliveryDateSortMark;

    @ApiModelProperty("创建日期排序标记；0:降序，1:升序")
    private Integer createTimeMark;

    @ApiModelProperty("高级搜索条件")
    private BizPurchaseOrderAdvancedReqVo advancedReqVo;

    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 主键id集合
     */
    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;
    private Boolean nullChargeUser;

    @ApiModelProperty("单据类型 1:合并订单，2：直发订单，3：重点订单, 4：无标记订单")
    private List<Integer> billType;

}
