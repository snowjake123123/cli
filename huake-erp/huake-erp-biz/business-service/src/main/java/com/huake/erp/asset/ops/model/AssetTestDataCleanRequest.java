package com.huake.erp.asset.ops.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 资产测试数据清理请求（按组织）。
 *
 * <p>按组织 ID 删除资产六大菜单（档案/采购/入库/领用/归还/处置）在指定日期之前产生的测试数据。
 * 预览调 /preview，执行物理删除调 /execute；执行时必须回填 confirmOrgId 与 orgId 一致做二次确认。</p>
 *
 * @author mcf
 * @since 2026-12-10
 */
@Data
@ApiModel(value = "AssetTestDataCleanRequest", description = "资产测试数据清理请求（按组织）")
public class AssetTestDataCleanRequest {

    @NotNull(message = "组织 ID 不能为空")
    @ApiModelProperty(value = "组织 ID（sys_organization.org_id）", required = true)
    private Long orgId;

    @ApiModelProperty(value = "截止日期（含），仅清理该日期之前的数据：档案按创建时间、单据按单据日期", required = true)
    private LocalDate beforeDate;

    @ApiModelProperty(value = "强制执行：true=跳过阻断项，仍只删除 beforeDate 之前的数据（仅 /execute 生效）。"
            + "日期之后仍保留的单据若引用了被删档案/单据会成为悬挂引用，其他收款单等不在清理范围的数据也保留，"
            + "请确认是纯测试数据再用")
    private Boolean force = Boolean.FALSE;

    @ApiModelProperty(value = "是否一并清理单据对应的审批运行时待办（pcs_ru_*，默认 true）")
    private Boolean includeApproval = Boolean.TRUE;

    @ApiModelProperty(value = "执行删除时必须回填与 orgId 完全相同的值，作为二次确认（仅 /execute 校验）")
    private Long confirmOrgId;
}
