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
 * 付款单列表查询请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款单列表查询请求参数实体类")
public class FmsPaymentBillReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -8463960800179263325L;

    @ApiModelProperty("制单人")
    private List<Long> createBy;

    @ApiModelProperty("申请人")
    private List<Long> applicant;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private List<Integer> billStatus;

    @ApiModelProperty("审核状态")
    private List<Integer> flowState;

    @ApiModelProperty("源单类型")
    private List<Integer> sourceBillType;

    @ApiModelProperty("单据日期排序")
    private Integer billDateSort;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("收款账户")
    private List<String> accountNames;

    @ApiModelProperty("付款账户")
    private List<String> paymentAccountName;

    @ApiModelProperty("是否红单 0 否 1 是")
    private List<Boolean> isRedBills;

    @ApiModelProperty("高级查询-关联单号-精确查询")
    private String relationCode;

    @ApiModelProperty("高级查询扩展-付款单id")
    private List<Long> paymentBillIds;

    @ApiModelProperty("高级查询-申请人-模糊查询")
    private String applyFor;

    @ApiModelProperty("高级查询-收款账户-模糊查询")
    private String accountName;

    @ApiModelProperty("高级查询-单据日期-按天查询")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

}
