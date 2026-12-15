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
 * ERP 发送到 WMS 的不可变历史迁移来源分片。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ToString
@TableName("wms_migration_source_fragment")
@ApiModel(value = "WmsMigrationSourceFragment", description = "ERP历史迁移来源分片")
public class WmsMigrationSourceFragment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    /**
     * WMS 租户组织 scope ID。
     */
    private Long scopeId;

    @ApiModelProperty("ERP本地迁移批次ID")
    private Long migrationBatchId;

    @ApiModelProperty("WMS迁移批次号快照")
    private String migrationBatchNo;

    @ApiModelProperty("接收该来源分片的稳定操作号")
    private String operationId;

    @ApiModelProperty("完整接收请求规范化摘要")
    private String requestDigest;

    @ApiModelProperty("接收WMS的不可变完整请求报文")
    private String requestPayload;

    @ApiModelProperty("来源阶段编码")
    private String stageCode;

    @ApiModelProperty("阶段内分片号")
    private Long fragmentNo;

    @ApiModelProperty("是否阶段最后分片: 0否 1是")
    private Integer finalFragmentFlag;

    @ApiModelProperty("来源游标起点")
    private String sourceCursorStart;

    @ApiModelProperty("来源游标终点")
    private String sourceCursorEnd;

    @ApiModelProperty("来源停写切点")
    private LocalDateTime sourceCutoffAt;

    @ApiModelProperty("ERP来源DTO和适配器版本")
    private String sourceSchemaVersion;

    @ApiModelProperty("本片使用的迁移规则版本")
    private String ruleVersion;

    @ApiModelProperty("分片根记录数")
    private Integer recordCount;

    @ApiModelProperty("分片子记录数")
    private Integer childRecordCount;

    @ApiModelProperty("分片数量摘要")
    private String quantityDigest;

    @ApiModelProperty("阶段累计摘要")
    private String stageDigest;

    @ApiModelProperty("规范化来源报文SHA-256")
    private String payloadDigest;

    @ApiModelProperty("发送WMS的不可变来源报文")
    private String payload;

    @ApiModelProperty("发送状态: 0已准备 1发送中 2WMS已接收 3已封存 4失败")
    private Integer sendStatus;

    @ApiModelProperty("WMS接收分片ID")
    private Long wmsFragmentId;

    @ApiModelProperty("重试次数")
    private Integer retryCount;

    @ApiModelProperty("最后错误码")
    private String lastErrorCode;

    @ApiModelProperty("最后错误信息")
    private String lastErrorMessage;

    @ApiModelProperty("WMS接收时间")
    private LocalDateTime acceptedAt;

    @ApiModelProperty("来源封存时间")
    private LocalDateTime sealedAt;

    @ApiModelProperty("当前来源发送实例标识")
    private String sendOwner;

    @ApiModelProperty("来源发送租约截止时间")
    private LocalDateTime sendLeaseUntil;

    @ApiModelProperty("下一次重试时间")
    private LocalDateTime nextRetryAt;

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

    @ApiModelProperty("租户ID")
    private Long tenantId;
}

