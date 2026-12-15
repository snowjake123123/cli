package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2023-12-14
 */
@Setter
@Getter
@ToString
@ApiModel("供应链运维统计报表")
public class SupplyChainReportStatisticVo implements Serializable {

    @ApiModelProperty("用户姓名id")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("新增产品数")
    private Integer newPdNum;

    @ApiModelProperty("优化产品数")
    private Integer optimizedPdNum;

    @ApiModelProperty(" 新增主营行业数量")
    private Integer newIndustryNum;

    @ApiModelProperty("优化主营行业数量")
    private Integer optimizedIndustryNum;

    @ApiModelProperty("应用方案数量")
    private Integer industryFileNum;

    @ApiModelProperty("新增供应商数")
    private Integer newSupplierNum;

    @ApiModelProperty("优化供应商数")
    private Integer optimizedSupplierNum;

    @ApiModelProperty("邮件跟进数")
    private Integer mailFollowUpNum;

    @ApiModelProperty("电话跟进数")
    private Integer phoneFollowUpNum;

    @ApiModelProperty("在线跟进数")
    private Integer onlineFollowUpNum;

    @ApiModelProperty("面谈跟进数")
    private Integer interviewFollowUpNum;

    @ApiModelProperty("收件数量")
    private Integer receivedNum;

    @ApiModelProperty("发件数量")
    private Integer shipmentNum;

    @ApiModelProperty("邮件回复率")
    private String mailResponseRate;

    @ApiModelProperty("未建档数量")
    private Integer undocumentedNum;

    @ApiModelProperty("产品档案完善率")
    private String pdCompletionRate;

    @ApiModelProperty("供货商档案完善率")
    private String supplierCompletionRate;

}
