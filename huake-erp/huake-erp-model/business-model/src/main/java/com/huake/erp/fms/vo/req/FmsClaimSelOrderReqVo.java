package com.huake.erp.fms.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 收款认领单选单筛选条件
 *
 * @author kimi
 * @since 2024-10-18
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsClaimSelOrderReqVo", description = "收款认领单选单筛选条件")
public class FmsClaimSelOrderReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -23980420156777417L;
    /**
     * 单据状态集合漏斗: 0 未完成 1执行中 2 已完成
     */
    @ApiModelProperty("订单类型漏斗，12内销13出口135跨境订单136在线订单")
    private List<Integer> orderTypes;
    /**
     * 制单人漏斗
     */
    @ApiModelProperty("制单人漏斗")
    private List<Long> createIds;
    /**
     * 客户漏斗
     */
    @ApiModelProperty("客户漏斗")
    private List<Long> customerIds;

    @ApiModelProperty("漏斗-国家")
    private List<String> countryNames;
    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     *
     * @see BizOrderCollectionStatusEnum
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatus;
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
}

