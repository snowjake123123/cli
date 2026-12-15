package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 合同详情与列表响应出参
 */
@Data
@ApiModel(value = "ContractRespVo", description = "合同-响应出参")
public class ContractRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Integer ARCHIVED_STATUS = 1;

    @ApiModelProperty("合同id")
    private Long contractId;

    @ApiModelProperty("合同编码")
    private String contractCode;

    @ApiModelProperty("合同名称")
    private String contractName;

    @ApiModelProperty("合同主体")
    private String contractEntity;

    @ApiModelProperty("合同类型 1行政合同 2业务合同 3商务合同")
    private Integer contractType;

    @ApiModelProperty("创建来源：0新建，1生成")
    private Integer recordSource;

    @ApiModelProperty("合同签订时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date agreementDate;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据ID")
    private Long billId;

    @ApiModelProperty("单据编码")
    private String billCode;

    @ApiModelProperty("单据制单人ID")
    private Long billSourceCreateBy;

    @ApiModelProperty("单据制单人名称")
    private String billSourceCreateName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("合同分类ID集合")
    private List<Long> categoryIdList;

    @ApiModelProperty("合同分类名称集合")
    private List<String> categoryNameList;

    @ApiModelProperty(hidden = true)
    private List<ContractCategoryRespVo> categoryInfoList;


    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("签约主体")
    private String signingEntity;

    @ApiModelProperty("制单人ID")
    private Long preparedBy;

    @ApiModelProperty("制单人")
    private String preparedName;

    @ApiModelProperty("提交人ID")
    private Long submitBy;

    @ApiModelProperty("提交人")
    private String submitName;

    @ApiModelProperty("合同开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractStartDate;

    @ApiModelProperty("合同结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractEndDate;

    @ApiModelProperty("归档状态：0未归档、1已归档")
    private Integer archiveStatus;

    @ApiModelProperty("归档人")
    private Long archivedBy;

    @ApiModelProperty("归档时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date archivedTime;

    @ApiModelProperty("删除人")
    private Long deletedBy;

    @ApiModelProperty("删除时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deletedTime;

    @ApiModelProperty("来源单据状态")
    private Integer billStatus;

    @ApiModelProperty("来源审核状态")
    private Integer billFlowState;

    @ApiModelProperty("商业发票号")
    private String commercialInvoiceNo;

    @ApiModelProperty("全部合同附件")
    private List<BizFileResp> fileList;

    /**
     * 根据归档状态返回是否已归档。
     */
    @ApiModelProperty("是否归档")
    public boolean isArchived() {
        return ARCHIVED_STATUS.equals(archiveStatus);
    }

}
