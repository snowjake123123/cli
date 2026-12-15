package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 单据详情查看权限校验入参
 *
 * @author xiaokang
 * @since 2024-11-14
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BizOrderPreBatchAuthorizeVo", description = "BizOrderPreAuthorizeVo提示信息对象")
public class BizOrderPreBatchAuthorizeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    @ApiModelProperty("制单人ID集合")
    private List<Long> createByList;

    @ApiModelProperty("菜单ID")
    private Long menuId;
}
