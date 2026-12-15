package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 补修对象的审计和验后结果。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修对象审计")
public class InventoryRepairItemRespVo {
    /**
     * 从afterPayload解析的全部问题；旧记录回退原因码，不截取为首个问题。
     */
    @ApiModelProperty("全部结构化问题，包含分类、来源ID、字段、前后证据值和建议")
    private List<InventoryRepairIssueRespVo> issues;

    /**
     * 主键。
     */
    private Long id;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 任务 ID。
     */
    private Long taskId;

    /**
     * 数据所属租户，全库结果用于区分跨租户同号对象。
     */
    private Long tenantId;

    /**
     * 数据所属组织。
     */
    private Long orgId;

    /**
     * 步骤。
     */
    private Integer step;

    /**
     * 修数对象。
     */
    private Long targetId;

    /**
     * 结果：1 修正，2 正确跳过，3 阻塞，4 失败，5 待核对，6 预检差异。
     */
    private Integer status;

    /**
     * 修正前证据 JSON。
     */
    private String beforePayload;

    /**
     * 期望与验后 JSON。
     */
    private String afterPayload;

    /**
     * 证据摘要。
     */
    private String evidenceDigest;

    /**
     * 原因码。
     */
    private String reasonCode;

    /**
     * 实际更新行数。
     */
    private Integer updatedRows;

}
