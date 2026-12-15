package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 指定补修任务的收尾核对报告；核对不代表业务补修通过。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("库存补修任务收尾核对报告")
public class InventoryRepairReconcileRespVo {
    /**
     * 请求核对的任务ID。
     */
    @ApiModelProperty("请求任务ID")
    private Long taskId;

    /**
     * 实际收尾边界，通常为原全库主任务ID。
     */
    @ApiModelProperty("实际核对及收尾的根任务ID")
    private Long rootTaskId;

    /**
     * 是否已持久化停止请求；停止不等于回滚、排空或安全关闭。
     */
    @ApiModelProperty("是否已请求停止领取新页；true不代表已关闭")
    private Boolean stopRequested;

    /**
     * 停止进度：0未请求，1已请求，2正在排空，3待核对，4已验证关闭。
     * 3仅表示ERP已取得执行隔离，远程未知结果仍须核对issues。
     */
    @ApiModelProperty("0未请求；1已请求停止；2正在排空；3待核对（可能仍有远程未知）；4收尾证明已通过")
    private Integer stopState;

    /**
     * 当前证据是否允许人工收尾；已终态任务为false，只读核对不尝试永久封页。
     */
    @ApiModelProperty("当前证据是否允许收尾；action=0为false时，action=1仍可能在取得永久封页证明后通过核对")
    private Boolean canClose;

    /**
     * 原管理收尾证明已通过完整前像及当前事实核验；仅任务状态标关闭不代表此值为true。
     * 重复核对不新增管理审计，新轮提交还会独立核验全部历史人工关闭根。
     */
    @ApiModelProperty("是否具有有效原收尾证明；缺失、损坏或当前事实冲突为false；submit仍独立核验全部历史关闭根，不代表业务补修通过")
    private Boolean closed;

    /**
     * 指定原子任务是否允许在原身份下恢复待核对的类型3预检页；不代表允许收尾。
     */
    @ApiModelProperty("是否允许action=2恢复指定原拣货预检页")
    private Boolean canResumePrecheck;

    /**
     * 本次明确申请恢复的原预检页是否已通过回执确认并提交本地审计与游标。
     */
    @ApiModelProperty("本次原预检页是否已确认恢复")
    private Boolean resumedPrecheck;

    /**
     * 本次核对摘要，包含身份、状态、游标与审计统计；单纯心跳刷新不使摘要失效。
     */
    @ApiModelProperty("本次证据摘要")
    private String evidenceDigest;

    /**
     * 阻塞原因码，sourceId为对应任务ID；不会将历史业务阻塞等同于收尾阻塞。
     */
    @ApiModelProperty("不允许收尾的原因及任务ID；closed=false时据此继续核对，不得手改状态或清审计")
    private List<InventoryRepairIssueRespVo> issues;

    /**
     * 根任务及其子任务的原状态、步骤、游标和历史计数。
     */
    @ApiModelProperty("核对任务状态列表")
    private List<InventoryRepairTaskRespVo> tasks;

    /**
     * 已保存的正目标对象审计数，包含预检和执行，不能作为主任务执行扫描数。
     */
    @ApiModelProperty("已提交对象审计数（预检和执行合计）")
    private Long objectCount;

    /**
     * 已保存的负目标页摘要数。
     */
    @ApiModelProperty("已提交页摘要数")
    private Long pageCount;

    /**
     * 对象审计记录的历史实际写行合计，本接口不会增加业务写行。
     */
    @ApiModelProperty("历史对象审计updatedRows合计")
    private Long updatedRows;
}
