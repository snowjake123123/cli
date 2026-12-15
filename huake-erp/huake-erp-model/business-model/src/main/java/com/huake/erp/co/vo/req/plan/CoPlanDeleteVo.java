package com.huake.erp.co.vo.req.plan;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 删除计划Vo
 *
 * @author lw
 * @date 2025/06/23
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPlanDeleteVo", description = "删除计划Vo")
public class CoPlanDeleteVo {

    /**
     * 计划id集合
     */
    @ApiModelProperty("计划id集合")
    private List<Long> planIds;

    /**
     * 删除类型 0：仅删除当前计划 1：删除当前计划及所有子计划
     */
    @ApiModelProperty("删除类型 0：仅删除当前计划 1：删除当前计划及所有子计划")
    private Integer type;

}
