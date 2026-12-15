package com.huake.erp.fms.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 开票通知单筛选条件
 *
 * @author kimi
 * @since 2023-06-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceNotificationReqVo", description = "开票通知单筛选条件")
public class FmsInvoiceNotificationReqVo extends PageVO implements Serializable {
    private static final long serialVersionUID = -23980420156777417L;
    /** **********************
     *  时间选框
     */
    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateEnd;

    /*************************
     *      列表漏斗
     */
    @ApiModelProperty("制单人漏斗")
    private List<Long> createIdList;

    @ApiModelProperty("发送状态漏斗")
    private List<Integer> sendStateList;


    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;
}

