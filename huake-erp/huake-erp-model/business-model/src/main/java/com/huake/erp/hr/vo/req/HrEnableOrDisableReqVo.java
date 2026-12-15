package com.huake.erp.hr.vo.req;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.user.annotation.HrModuleId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * HR 模块专用的启用禁用请求对象，继承基础启停 VO，加入状态键值对以兼容修改记录。
 *
 * @author lwk
 * @since 2026-06-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "HrEnableOrDisableReqVo", description = "HR 启用停用公用 VO 对象")
public class HrEnableOrDisableReqVo implements EditBase, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @HrModuleId
    @NotEmpty(message = "{NotEmpty.EnableOrDisableReqVo.idList}")
    @ApiModelProperty("操作id")
    private List<Long> idList;

    @NotNull(message = "{NotNull.EnableOrDisableReqVo.status}")
    @ApiModelProperty("状态 0-启用 1-停用")
    private Integer status;

    @Override
    public Long getMId() {
        return CollUtil.isNotEmpty(idList) ? idList.get(0) : null;
    }
}
