package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品名称筛选条件
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysProductNameReqVo", description = "产品名称-筛选条件")
public class SysProductNameReqVo extends PageVO {
    private static final long serialVersionUID = 8751484832886671568L;

    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用，筛选状态使用")
    private Integer status;
    /**
     * 所属组织id
     */
    @ApiModelProperty(hidden = true, value = "所属组织id，可以不填")
    private Long orgId;
}

