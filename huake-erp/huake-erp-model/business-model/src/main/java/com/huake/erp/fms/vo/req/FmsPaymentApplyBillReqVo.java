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
 * 付款申请单查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款申请单查询参数实体类")
public class FmsPaymentApplyBillReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -7224653689693277389L;

    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private List<Integer> billStatus;

    @ApiModelProperty("审核状态")
    private List<Integer> flowState;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("付款状态（仅在列表展示）")
    private List<Integer> paymentStatus;

    @ApiModelProperty("排序字段,按照枚举 FmsPaymentApplyBillSortEnum")
    private Integer sortField;

    @ApiModelProperty("排序字段名称")
    private String sortFieldName;

    @ApiModelProperty("期望付款日期排序; DESC：降序，ASC：升序")
    private String sortMark = "DESC";

    @ApiModelProperty("付款时间排序; DESC：降序，ASC：升序")
    private String paymentTimeSort;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("申请人")
    private List<String> createNames;

    @ApiModelProperty("高级-申请人")
    private String createName;

    @ApiModelProperty("关联订单编码")
    private String relatedCode;

    @ApiModelProperty("收款账户")
    private String accountName;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;


}
