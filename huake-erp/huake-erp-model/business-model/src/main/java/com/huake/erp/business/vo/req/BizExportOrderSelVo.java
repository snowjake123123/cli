package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 出口订单分页列表查询数据
 *
 * @author heyangyang
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("出口订单分页列表查询数据")
@EqualsAndHashCode(callSuper = true)
public class BizExportOrderSelVo extends PageVO implements Serializable {

    private static final long serialVersionUID = -5532415560495228463L;


    /**
     * 主键id集合
     */
    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;

    @ApiModelProperty(value = "销售部门ID集")
    private List<Long> deptIds;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("完成状态判断 0 未完成 2 已完成")
    private Integer completeStatus;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 高级搜索条件
     */
    @ApiModelProperty(value = "高级搜索条件")
    private AdvancedVo advanced;

    /**
     * 单据状态集合: 1 未完成 2 执行中 3 已完成 4 已作废
     */
    @ApiModelProperty("单据状态集合: 1 未完成 2 执行中 3 已完成 4 已作废")
    private List<Integer> documentStatuses;

    @ApiModelProperty(value = "制单人id集合")
    private List<Long> preparedByList;

    @ApiModelProperty(value = "创建人集合")
    private List<Long> createByList;

    @ApiModelProperty(value = "客户分管人")
    private List<Long> chargeUserIdList;

    @ApiModelProperty(value = "客户协作人")
    private List<Long> cooperationByList;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(hidden = true)
    private Boolean nullChargeUser;

    @ApiModelProperty(value = "当前操作人")
    private Long userId;

    /**
     * 审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 6 空
     */
    @ApiModelProperty("审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交")
    private List<Integer> flowStateList;

    /**
     * 收款状态集合: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态集合: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatuses;

    /**
     * 入库状态集合: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态集合: 0 未入库 1 部分入库 2 已入库")
    private List<Integer> warehousingStatuses;

    /**
     * 出运状态集合 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态集合 0 未出运 1 部分出运  2 已出运")
    private List<Integer> shipmentStatuses;

    @ApiModelProperty(value = "产品类型: 0 纯赠品 1 含赠品 2 无赠品")
    private List<Integer> giftTypes;

    /**
     * 单据日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "单据日期排序 asc 升序  desc降序")
    private String documentDateSort;

    /**
     * 交货日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "交货日期排序 asc 升序  desc降序")
    private String deliveryDateSort;

    /**
     * 本位币金额 asc 升序  desc降序
     */
    @ApiModelProperty(value = "本位币金额 asc 升序  desc降序")
    private String baseCurrencyOrderAmountMark;

    /**
     * 交货日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "创建日期排序 asc 升序  desc降序")
    private String createTimeSort;

}

