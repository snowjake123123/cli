package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "EdmCustomerGroupMergeVo", description = "EdmCustomerGroupMergeVo对象")
public class EdmCustomerGroupMergeVo {

    @ApiModelProperty(value = "合并客群ID")
    private List<Long> groupIds;

    /**
     * 客群名称
     */
    @ApiModelProperty(value = "客群名称")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.EdmCustomerGroupMergeVo.name}")
    @NotNull(message = "{NotNull.EdmCustomerGroupMergeVo.name}")
    private String name;
}
