package com.huake.erp.fms.vo.req;


import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 收款认领单筛选条件
 *
 * @author kimi
 * @since 2023-05-25
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsCollectionClaimReqVo", description = "收款认领单筛选条件")
public class FmsCollectionClaimReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -23980420156777417L;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateEnd;
    /**
     * 完成状态tab页筛选
     */
    @ApiModelProperty("完成状态tab页筛选 1 未完成  4 已完成")
    private Integer completeStatus;
    /**
     * 单据日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "单据日期排序 0 降序  1升序")
    private Integer orderDateSort;
    /**
     * 单据状态集合漏斗: 0 未完成 1执行中 2 已完成
     */
    @ApiModelProperty("单据状态集合漏斗: 1未完成2待认领3已认领4已完成 ")
    private List<Integer> orderStatuses;
    /**
     * 制单人漏斗
     */
    @ApiModelProperty("制单人漏斗")
    private List<Long> createIds;

    private Long userId;
    /**
     * 到账日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "到账日期排序 0 降序  1升序")
    private Integer receiveDateSort;
    /**
     * 收款账户漏斗
     */
    @ApiModelProperty("收款账户漏斗")
    private List<Long> receiptAccountIds;
    /**
     * 关联订单类型
     */
    @ApiModelProperty("关联订单类型")
    private List<Long> sourceOrderTypes;
    /**
     * 认领人ids漏斗
     */
    @ApiModelProperty("认领人漏斗ids")
    private List<Long> claimantIds;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty("漏斗-国家")
    private List<String> countryNames;

    @ApiModelProperty("漏斗-部门ID")
    private List<Long> deptIds;

    @ApiModelProperty("漏斗-客户名称")
    private List<String> saleOrderCustomerNames;

    @ApiModelProperty(value = "收汇金额排序 0 降序  1升序")
    private Integer remittanceAmountSort;

    @ApiModelProperty(value = "结汇金额排序 0 降序  1升序")
    private Integer arrivalAmountSort;

    @ApiModelProperty(value = "状态排序后端用：：1：未完成，7待认领，8已认领，3已完成，5已作废排序")
    private String statusSort;

    public String getStatusSort() {
        return CollUtil.join(CollUtil.toList(BizOrderStatusEnum.UN_COMPLETED.getValue(),
                BizOrderStatusEnum.TO_CLAIM.getValue(),
                BizOrderStatusEnum.CLAIMED.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue(),
                BizOrderStatusEnum.CANCELLED.getValue()), ",");
    }

    @ApiModelProperty("高级搜索条件")
    private List<AdvancedSearch> advances;

    /**
     * 高级搜索
     *
     * @author kimi
     * @since 2026-05-06
     **/
    @Data
    @ApiModel(value = "FmsClaimSelOrderReqVo.AdvancedSearch", description = "收款认领单高级搜索条件")
    public static class AdvancedSearch {
        @ApiModelProperty("运算符：1-等于，2-大于，3-小于，4-大于等于，5-小于等于，6-介于")
        private Integer symbol;
        @ApiModelProperty("字段名: 单据日期-orderDate，到账日期-receiveDate，到账金额-arrivalAmount，实收金额-receivedAmountCNY")
        private String name;
        @ApiModelProperty("值")
        private List<Object> values;
    }
}

