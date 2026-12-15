package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 合同分类请求入参
 */
@Data
@ApiModel(value = "ContractCategoryReqVo", description = "合同分类-请求入参")
public class ContractCategoryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "分类id, 修改时必填")
    private Long categoryId;

    @ApiModelProperty(value = "分类编码")
    private String categoryCode;

    @ApiModelProperty(value = "分类中文名称", required = true)
    private String categoryCnName;

    @ApiModelProperty(value = "分类英文名称")
    private String categoryEnName;

    @ApiModelProperty(value = "上级分类id", required = true)
    private Long parentId;

    @ApiModelProperty(value = "合同类型 (1行政合同 2业务合同 3商务合同)", required = true)
    @NotNull(message = "{NotNull.SysContractReqVo.contractType}")
    private Integer contractType;

    @ApiModelProperty(value = "备注")
    private String remarks;


    @ApiModelProperty("是否启用")
    private Boolean enabled;

}
