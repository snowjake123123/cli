package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 合同来源单据的内部查询投影，不接受前端赋值。
 *
 * @author sunxk
 * @since 2026-10-28
 */
@Data
public class ContractSourceBillVo {
    @ApiModelProperty("来源单据ID")
    private Long billId;
    @ApiModelProperty("来源类型")
    private Integer billType;
    @ApiModelProperty("来源编号")
    private String billCode;
    @ApiModelProperty("单据日期")
    private Date billDate;
    @ApiModelProperty("交易对方")
    private String contractEntity;
    @ApiModelProperty("业务状态")
    private Integer billStatus;
    @ApiModelProperty("审核状态")
    private Integer flowState;
    @ApiModelProperty("源制单人")
    private Long preparedBy;
    @ApiModelProperty("源制单人名称")
    private String preparedName;
    @ApiModelProperty("来源审批模型ID，0表示免审")
    private Long instanceId;
    @ApiModelProperty("流程发起人")
    private Long submitBy;
    @ApiModelProperty("组织名称")
    private String orgName;
}
