package com.huake.erp.wms.migration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ERP 历史库存迁移编排批次。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ToString
@TableName("wms_migration_batch")
@ApiModel(value = "WmsMigrationBatch", description = "ERP历史库存迁移编排批次")
public class WmsMigrationBatch implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("迁移类型: 0生产迁移 1历史批次初始化 2效期初始化 3在途初始化 4旧系统回迁")
    private Integer migrationType;

    @ApiModelProperty("准备模式；只有 FULL 批次允许正式回放")
    private MigrationPrepareMode prepareMode;


    @ApiModelProperty("关联发布ID")
    private String releaseId;

    @ApiModelProperty("生产切点ID")
    private String cutoverId;

    @ApiModelProperty("旧系统回迁ID")
    private String fallbackId;

    @ApiModelProperty("历史初始化业务日期")
    private LocalDate initializationBusinessDate;

    @ApiModelProperty("历史系统批次初始化结果摘要")
    private String legacyBatchInitializationDigest;

    @ApiModelProperty("发起操作人ID")
    private Long operatorId;

    @ApiModelProperty("复核人ID")
    private Long reviewerId;

    @ApiModelProperty("发布或迁移工单号")
    private String ticketNo;

    @ApiModelProperty("迁移原因和人工说明")
    private String reasonRemark;

    @ApiModelProperty("调用WMS预检查的稳定操作号")
    private String precheckOperationId;

    @ApiModelProperty("WMS预检查请求摘要")
    private String precheckRequestDigest;

    @ApiModelProperty("预检查首次完整请求报文")
    private String precheckRequestPayload;

    @ApiModelProperty("来源封存稳定操作号")
    private String sourceSealOperationId;

    @ApiModelProperty("来源封存请求摘要")
    private String sourceSealRequestDigest;

    @ApiModelProperty("来源封存首次完整请求报文")
    private String sourceSealRequestPayload;

    @ApiModelProperty("执行及续跑复用的稳定操作号")
    private String executeOperationId;

    @ApiModelProperty("执行请求摘要")
    private String executeRequestDigest;

    @ApiModelProperty("执行首次完整请求报文")
    private String executeRequestPayload;

    @ApiModelProperty("成本结果封存稳定操作号")
    private String costSealOperationId;

    @ApiModelProperty("成本结果封存请求摘要")
    private String costSealRequestDigest;

    @ApiModelProperty("成本结果封存首次完整请求报文")
    private String costSealRequestPayload;

    @ApiModelProperty("对账稳定操作号")
    private String reconcileOperationId;

    @ApiModelProperty("对账请求摘要")
    private String reconcileRequestDigest;

    @ApiModelProperty("对账首次完整请求报文")
    private String reconcileRequestPayload;

    @ApiModelProperty("废弃稳定操作号")
    private String discardOperationId;

    @ApiModelProperty("废弃请求摘要")
    private String discardRequestDigest;

    @ApiModelProperty("废弃首次完整请求报文")
    private String discardRequestPayload;

    @ApiModelProperty("WMS返回的迁移批次号")
    private String migrationBatchNo;

    @ApiModelProperty("WMS迁移批次ID")
    private Long wmsMigrationBatchId;

    @ApiModelProperty("ERP历史批次初始化编号")
    private String initializationNo;

    @ApiModelProperty("来源停写切点")
    private LocalDateTime sourceCutoffAt;

    @ApiModelProperty("ERP备份或只读快照引用")
    private String sourceSnapshotRef;

    @ApiModelProperty("ERP来源DTO和表适配器版本")
    private String sourceSchemaVersion;

    @ApiModelProperty("WMS返回的转换规则版本")
    private String ruleVersion;

    @ApiModelProperty("各来源表物理水位、数量和摘要JSON")
    private String tableWatermarks;

    @ApiModelProperty("全部来源阶段和分片清单JSON")
    private String sourceManifest;

    @ApiModelProperty("全部来源清单规范化摘要")
    private String sourceManifestDigest;

    @ApiModelProperty("已准备来源分片数")
    private Long sourceFragmentCount;

    @ApiModelProperty("来源状态: 0准备中 1待发送 2发送中 3WMS已封存 4阻断 5失败")
    private Integer sourceStatus;

    @ApiModelProperty("总体编排状态")
    private Integer orchestrationStatus;

    @ApiModelProperty("当前处理阶段编码")
    private String currentStageCode;

    @ApiModelProperty("最后成功检查点")
    private String checkpoint;

    @ApiModelProperty("检查点上下文快照JSON")
    private String checkpointPayload;

    @ApiModelProperty("WMS成本事实分片数")
    private Long costFactFragmentCount;

    @ApiModelProperty("WMS成本事实总摘要")
    private String costFactDigest;

    @ApiModelProperty("声明ERP成本结果分片数")
    private Long costResultFragmentCount;

    @ApiModelProperty("已接收ERP成本结果分片数")
    private Long receivedCostResultFragmentCount;

    @ApiModelProperty("ERP成本结果总摘要")
    private String costResultDigest;

    @ApiModelProperty("失败后是否允许按原请求续跑: 0否 1是；一次性迁移阻断后固定为0")
    private Integer retryableFlag;

    @ApiModelProperty("当前ERP编排实例标识")
    private String executionOwner;

    @ApiModelProperty("当前ERP编排租约截止时间")
    private LocalDateTime executionLeaseUntil;

    @ApiModelProperty("编排领取次数")
    private Integer attemptNo;

    @ApiModelProperty("历史兼容字段；一次性迁移不使用自动重试")
    private LocalDateTime nextRetryAt;

    @ApiModelProperty("迁移开始时间")
    private LocalDateTime startedAt;

    @ApiModelProperty("迁移完成时间")
    private LocalDateTime completedAt;

    @ApiModelProperty("WMS来源封存时间")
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

    @ApiModelProperty("总批次控制组织ID；全租户全组织迁移固定为0，真实组织见scope")
    private Long orgId;

    @ApiModelProperty("总批次控制租户ID；全租户全组织迁移固定为0，真实租户见scope")
    private Long tenantId;
}

