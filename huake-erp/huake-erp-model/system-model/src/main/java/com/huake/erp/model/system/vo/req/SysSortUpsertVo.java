package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 排序入参
 *
 * @author kimi
 * @since 2023-11-24
 **/
@Data
@ApiModel(value = "SortUpsertVo", description = "排序入参")
public class SysSortUpsertVo {
    @ApiModelProperty(value = "排序详情")
    @NotNull(message = "{NotNull.SysSortUpsertVo.sortVos}")
    private List<SysSortVo> sortVos;

    @ApiModelProperty(value = "数据类型：0基础资料1辅助资料2计量单位")
    @NotNull(message = "{NotNull.SysSortUpsertVo.dataType}")
    private Integer dataType;

}
