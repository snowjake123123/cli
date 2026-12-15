package com.huake.erp.user.vo.req;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.user.annotation.HrModuleId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 岗位启用禁用VO(HR专用)，实现EditBase支持diff比对
 *
 * @author lwk
 * @since 2026-06-09
 */
@Getter
@Setter
@ApiModel(value = "SysPostHrEnableOrDisableVo", description = "岗位启用禁用VO(HR专用)")
public class SysPostHrEnableOrDisableVo implements EditBase, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 切面通过此字段获取 moduleIds
     */
    @HrModuleId
    @NotEmpty(message = "操作id列表不能为空")
    @ApiModelProperty("操作id列表")
    private List<Long> idList;

    @NotNull(message = "状态不能为空")
    @ApiModelProperty("状态 0-启用 1-停用")
    private Integer status;

    @Override
    public Long getMId() {
        return CollUtil.isNotEmpty(idList) ? idList.get(0) : null;
    }
}
