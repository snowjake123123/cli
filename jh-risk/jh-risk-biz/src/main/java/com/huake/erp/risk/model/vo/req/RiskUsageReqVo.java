package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-使用量查看查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskUsageReqVo", description = "风控-使用量查看查询VO")
public class RiskUsageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 8821394728104937576L;

    @ApiModelProperty("部门ID筛选")
    private Long deptId;

    @ApiModelProperty("账号/姓名关键词（匹配 real_name 或 user_no）")
    private String keyword;

    @ApiModelProperty("租户ID（服务端注入，行查询按当前租户隔离）")
    private Long tenantId;

    @ApiModelProperty("组织ID（服务端注入，行查询按当前组织隔离）")
    private Long orgId;

    @ApiModelProperty("受控模块ID筛选（空=全部，仅影响展示列）")
    private List<Long> moduleIds;

    @ApiModelProperty("单元格状态筛选 NORMAL/EXCEED/BLOCKED/WHITELIST")
    private String status;

    @ApiModelProperty("排序字段 usageRate-使用率 browseCount-使用量 userName-用户名，默认 usageRate")
    private String sortField;

    @ApiModelProperty("排序方向 asc/desc，默认 desc")
    private String sortOrder;

}
