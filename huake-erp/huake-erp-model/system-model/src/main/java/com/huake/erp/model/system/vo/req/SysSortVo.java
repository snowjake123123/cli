package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 排序详情
 *
 * @author kimi
 * @since 2023-11-24
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "SortVo", description = "排序详情")
public class SysSortVo {
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "排序")
    private Integer sort;
}
