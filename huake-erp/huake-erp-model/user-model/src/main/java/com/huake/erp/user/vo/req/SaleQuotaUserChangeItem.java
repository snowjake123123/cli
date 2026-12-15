package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 销售目标用户变更明细项
 *
 * @author lwk
 * @since 2026-08-18
 */
@Data
@ApiModel("销售目标用户变更明细项")
public class SaleQuotaUserChangeItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("移除的部门ID列表")
    private List<Long> removedDeptIds;

    @ApiModelProperty("调岗后新增的部门ID列表")
    private List<Long> addedDeptIds;

    @ApiModelProperty("单用户离职日期（优先于DTO.actionTime）")
    private LocalDateTime dimissionDate;
}
