package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.util.Collection;
import java.util.List;

/**
 * 基础资料筛选条件
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBaseDataReqVo", description = "基础资料-筛选条件")
public class SysBaseDataReqVo extends PageVO {

    /**
     * 基础资料类型
     */
    @ApiModelProperty("基础资料类型")
    @NotBlank(message = "{NotBlank.SysBaseDataReqVo.baseDataType}")
    private String baseDataType;

    /**
     * 启用禁用状态
     */
    @ApiModelProperty("启用禁用状态")
    private Integer status;

    @ApiModelProperty("启用禁用状态集合")
    private Collection<Integer> baseStateList;

    private Long tenantId;

    @ApiModelProperty("启用禁用状态")
    private Long countryId;

    @ApiModelProperty("应用单据")
    private Integer useBill;

    @ApiModelProperty("应用单据集合")
    private List<Integer> useBillList;

    @ApiModelProperty("是否系统内置")
    private Boolean isBuildIn;
}

