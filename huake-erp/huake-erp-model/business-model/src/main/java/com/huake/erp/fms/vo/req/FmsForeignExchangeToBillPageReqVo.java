package com.huake.erp.fms.vo.req;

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
 * 外汇到账单分页查询条件封装
 *
 * @author heyangyang
 * @since 2023-06-02
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("外汇到账单分页查询条件封装")
public class FmsForeignExchangeToBillPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -665807084726697193L;

    /**
     * 单据状态 0未完成1 3已完成
     */
    @ApiModelProperty("单据状态 1 未完成  4 已完成")
    private List<Integer> orderStatus;

    /**
     * 单据日期开始时间
     */
    @ApiModelProperty("单据日期开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateBegin;

    /**
     * 单据日期结束时间
     */
    @ApiModelProperty("单据日期结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateEnd;

    /**
     * 单据类型 34 收款认领单 35 外汇到账单 36 收款单
     */
    @ApiModelProperty(value = "单据类型 34 收款认领单 35 外汇到账单 36 收款单")
    private Integer orderType;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty("漏斗筛选-认领人")
    private List<Long> claimantList;

    @ApiModelProperty("漏斗筛选-收款账户")
    private List<Long> accountIds;

}
