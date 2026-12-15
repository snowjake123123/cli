package com.huake.erp.model.system.vo.req;

import com.huake.erp.user.vo.req.CommonDataVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 合同分类树排序入参
 */
@Getter
@Setter
@ApiModel(value = "ContractCategoryTreeSortVo", description = "合同分类树排序入参")
public class ContractCategoryTreeSortVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.ContractCategoryTreeSortVo.idList}")
    @ApiModelProperty(value = "分类排序树", required = true)
    private List<CommonDataVo> idList;

    @NotNull(message = "{NotNull.ContractCategoryTreeSortVo.contractType}")
    @Min(value = 1, message = "{Min.ContractCategoryTreeSortVo.contractType}")
    @Max(value = 3, message = "{Max.ContractCategoryTreeSortVo.contractType}")
    @ApiModelProperty(value = "合同类型 (1行政合同 2业务合同 3商务合同)", required = true)
    private Integer contractType;
}
