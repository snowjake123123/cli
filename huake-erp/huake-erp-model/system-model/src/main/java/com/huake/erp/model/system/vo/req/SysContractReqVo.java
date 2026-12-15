package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 合同保存/更新请求入参
 */
@Data
@ApiModel(value = "SysContractReqVo", description = "合同-请求入参")
public class SysContractReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "合同id, 修改时必填")
    private Long contractId;

    @ApiModelProperty(value = "合同名称", required = true)
    @Length(max = 512, message = "{Size.SysContractReqVo.contractName}")
    private String contractName;

    @ApiModelProperty(value = "合同编码", required = true)
    @Length(max = 255, message = "{Size.SysContractReqVo.contractCode}")
    private String contractCode;

    @ApiModelProperty(value = "合同类型 (1行政合同 2业务合同 3商务合同)", required = true)
    @NotNull(message = "{NotNull.SysContractReqVo.contractType}")
    private Integer contractType;

    @ApiModelProperty(value = "合同分类id集合", required = true)
    private List<Long> categoryIdList;

    @ApiModelProperty(value = "合同主体", required = true)
    @Length(max = 256, message = "{Size.SysContractReqVo.contractEntity}")
    private String contractEntity;

    @ApiModelProperty(value = "合同签订时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date agreementDate;

    @ApiModelProperty(value = "关联单据类型 (业务合同所需)")
    private Integer billType;

    @ApiModelProperty(value = "关联单据ID (业务合同所需)")
    private Long billId;

    @ApiModelProperty(value = "关联单据编码 (业务合同所需)")
    private String billCode;

    @ApiModelProperty(value = "关联单据制单人ID (业务合同所需)")
    private Long billSourceCreateBy;

    @ApiModelProperty(value = "关联单据制单人名称 (业务合同所需)")
    private String billSourceCreateName;

    @ApiModelProperty(value = "备注")
    @Length(max = 250, message = "{Size.SysContractReqVo.remarks}")
    private String remarks;

    @ApiModelProperty(value = "合同附件信息")
    private BizFileReq fileReq;


    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("签约主体")
    private String signingEntity;

    @ApiModelProperty("合同开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractStartDate;

    @ApiModelProperty("合同结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractEndDate;

    @ApiModelProperty("记录来源：0新建，1生成")
    private Integer recordSource;

}
