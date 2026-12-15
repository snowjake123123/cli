package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 部门排序调整
 *
 * @author heyangyang
 * @since 2023-09-25
 */
@Getter
@Setter
public class CommonDataVo implements Serializable {

    /**
     * 部门id
     */
    @NotNull(message = "{NotNull.CommonDataVo.id}")
    @ApiModelProperty("id")
    private Long id;

    /**
     * 子部门id集合
     */
    @ApiModelProperty("子集id集合")
    private List<CommonDataVo> childList;

}
