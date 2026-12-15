package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 合同分类响应出参
 */
@Data
@ApiModel(value = "ContractCategoryRespVo", description = "合同分类-响应出参")
public class ContractCategoryRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty("分类中文名称")
    private String categoryCnName;

    @ApiModelProperty("分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("上级分类id")
    private Long parentId;

    @ApiModelProperty("上级分类中文名称（分页/联表查询时填充）")
    private String parentCategoryCnName;

    @ApiModelProperty("上级分类英文名称（分页/联表查询时填充）")
    private String parentCategoryEnName;

    @ApiModelProperty("合同类型 (1行政合同 2业务合同 3商务合同)")
    private Integer contractType;

    @ApiModelProperty("排序号")
    private Integer sort;

    @ApiModelProperty("是否内置数据（true-是，false-否）")
    private Boolean initData;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("子分类列表")
    private List<ContractCategoryRespVo> children = new ArrayList<>();


    @ApiModelProperty("是否启用")
    private Boolean enabled;

}
