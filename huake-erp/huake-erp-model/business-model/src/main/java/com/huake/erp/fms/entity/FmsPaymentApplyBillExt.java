package com.huake.erp.fms.entity;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 付款申请单信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("付款申请单信息实体类")
public class FmsPaymentApplyBillExt implements Serializable {
    @Serial
    private static final long serialVersionUID = 4143607042234348699L;

    @ApiModelProperty("付款申请单基础信息")
    private FmsPaymentApplyBillBase base;

    @ApiModelProperty("付款申请单关联订单信息集合")
    private List<FmsApplyBillRelationOrder> relationBillList;

    @ApiModelProperty("是否提交")
    private Boolean isSubmit;

    @ApiModelProperty("业务伙伴名称")
    private String bpName;

    @ApiModelProperty("是否重复")
    private Boolean repeatOrNot;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;
}
