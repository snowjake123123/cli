package com.huake.erp.wms.migration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * ERP 历史迁移成本事实或成本结果的不可变分片。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
@ToString
@TableName("wms_migration_cost_fragment")
@ApiModel(value = "WmsMigrationCostFragment", description = "ERP历史迁移成本分片")
public class WmsMigrationCostFragment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("ERP本地迁移批次ID")
    private Long migrationBatchId;

    @ApiModelProperty("分片类型: 0 WMS成本事实 1 ERP成本结果")
    private Integer fragmentType;

    @ApiModelProperty("类型内分片号，从1递增")
    private Long fragmentNo;

    @ApiModelProperty("是否类型内最后分片: 0否 1是")
    private Integer finalFragmentFlag;

    @ApiModelProperty("分片记录数")
    private Integer recordCount;

    @ApiModelProperty("成本分片稳定操作号")
    private String operationId;

    @ApiModelProperty("完整请求规范化摘要")
    private String requestDigest;

    @ApiModelProperty("首次完整请求报文")
    private String requestPayload;

    @ApiModelProperty("分片报文摘要")
    private String payloadDigest;

    @ApiModelProperty("不可变成本分片报文")
    private String payload;

    @ApiModelProperty("处理状态: 0已准备 1处理中 2已确认 3失败")
    private Integer fragmentStatus;

    @ApiModelProperty("WMS成本结果分片ID")
    private Long remoteFragmentId;

    @ApiModelProperty("重试次数")
    private Integer retryCount;

    @ApiModelProperty("下一次重试时间")
    private LocalDateTime nextRetryAt;

    @ApiModelProperty("远程接收时间")
    private LocalDateTime acceptedAt;

    @ApiModelProperty("成本结果封存时间")
    private LocalDateTime sealedAt;

    @ApiModelProperty("最后错误码")
    private String lastErrorCode;

    @ApiModelProperty("最后错误信息")
    private String lastErrorMessage;

    @ApiModelProperty("乐观锁版本")
    private Long version;

    @ApiModelProperty("删除标志: 0未删除 1已删除")
    private Integer deleteFlag;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * scope 业务租户 ID（成本事实冻结归属的业务租户）。
     */
    private Long scopeTenantId;

    /**
     * scope 业务组织 ID（成本事实冻结归属的业务组织）。
     */
    private Long scopeOrgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}

