package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Saga 管理端强制重试结果。
 *
 * @author 杨海生
 * @since 2026-09-11
 */
@Data
@ApiModel(value = "SagaAdminRetryResp", description = "Saga管理端强制重试结果")
public class SagaAdminRetryResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 被重置为立即到期的步骤数。
     */
    @ApiModelProperty(value = "被重置为立即到期的步骤数")
    private Integer resetStepCount;

    /**
     * 逐实例推进结果。
     */
    @ApiModelProperty(value = "逐实例推进结果")
    private List<Execution> executions;

    /**
     * 单实例推进结果。
     *
     * @author 杨海生
     * @since 2026-09-11
     */
    @Data
    @ApiModel(value = "SagaAdminRetryResp.Execution", description = "Saga单实例推进结果")
    public static class Execution implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * Saga 实例 ID。
         */
        @ApiModelProperty(value = "Saga实例ID")
        private Long sagaId;

        /**
         * 推进后的实例状态。
         */
        @ApiModelProperty(value = "推进后的实例状态")
        private Integer sagaStatus;

        /**
         * 推进过程中的异常信息。
         */
        @ApiModelProperty(value = "推进过程中的异常信息")
        private String errorMessage;

        /**
         * 推进后的步骤快照。
         */
        @ApiModelProperty(value = "推进后的步骤快照")
        private List<Step> steps;
    }

    /**
     * 步骤快照。
     *
     * @author 杨海生
     * @since 2026-09-11
     */
    @Data
    @ApiModel(value = "SagaAdminRetryResp.Step", description = "Saga步骤快照")
    public static class Step implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 步骤序号。
         */
        @ApiModelProperty(value = "步骤序号")
        private Integer stepNo;

        /**
         * 步骤阶段：1 正向、2 补偿。
         */
        @ApiModelProperty(value = "步骤阶段：1正向 2补偿")
        private Integer stepPhase;

        /**
         * 步骤类型：1 远程、2 本地。
         */
        @ApiModelProperty(value = "步骤类型：1远程 2本地")
        private Integer stepType;

        /**
         * 本地处理器标识。
         */
        @ApiModelProperty(value = "本地处理器标识")
        private String handlerKey;

        /**
         * 步骤状态。
         */
        @ApiModelProperty(value = "步骤状态")
        private Integer stepStatus;

        /**
         * 已重试次数。
         */
        @ApiModelProperty(value = "已重试次数")
        private Integer retryCount;

        /**
         * 下次重试时间。
         */
        @ApiModelProperty(value = "下次重试时间")
        private LocalDateTime nextRetryAt;

        /**
         * 最后错误码。
         */
        @ApiModelProperty(value = "最后错误码")
        private String lastErrorCode;

        /**
         * 最后错误信息。
         */
        @ApiModelProperty(value = "最后错误信息")
        private String lastErrorMessage;

        /**
         * 最近一次查询未知错误码。
         */
        @ApiModelProperty("最近一次查询未知错误码")
        private String lastQueryErrorCode;

        /**
         * 最近一次查询未知说明。
         */
        @ApiModelProperty("最近一次查询未知说明")
        private String lastQueryErrorMessage;
    }
}
