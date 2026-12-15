package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 业务伙伴排序
 *
 * @author heyangyang
 * @since 2023-10-07
 */
@Getter
@Setter
public class CommonPartnerTreeSortVo {
    /**
     * 部门排序集合
     */
    @NotNull(message = "{NotNull.CommonPartnerTreeSortVo.idList}")
    @ApiModelProperty("部门排序集合")
    List<CommonDataVo> idList;

    /**
     * 关联类型 0-供货商 1-承运商 2-服务商
     */
    @ApiModelProperty(value = "关联类型 0-供货商 1-承运商 2-服务商")
    @Min(value = 0, message = "{Min.CommonPartnerTreeSortVo.objType}")
    @Max(value = 2, message = "{Max.CommonPartnerTreeSortVo.objType}")
    @NotNull(message = "{NotNull.CommonPartnerTreeSortVo.objType}")
    private Integer objType;
}
