package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 部门排序
 *
 * @author heyangyang
 * @since 2023-09-26
 */
@Getter
@Setter
public class CommonTreeSortVo {
    /**
     * 部门排序集合
     */
    @NotNull(message = "{NotNull.CommonTreeSortVo.idList}")
    @ApiModelProperty("部门排序集合")
    List<CommonDataVo> idList;

    /**
     * 组织id
     */
    @NotNull(message = "{NotNull.CommonTreeSortVo.orgId}")
    @ApiModelProperty("缺少必要的组织信息")
    private Long orgId;


}
