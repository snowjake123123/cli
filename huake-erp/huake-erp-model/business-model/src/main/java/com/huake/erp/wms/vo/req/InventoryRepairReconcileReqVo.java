package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

/**
 * 指定库存补修任务的核对、人工收尾或原拣货预检页恢复请求，不支持执行页重试与强制放行。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("库存补修任务核对请求")
public class InventoryRepairReconcileReqVo {
    /**
     * 主任务或独立子任务ID；全库子任务自动定位其原主任务。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "指定正整数任务ID；全库子任务自动追溯原根任务，action=2须传指定原拣货预检子任务ID", required = true)
    private Long taskId;

    /**
     * 操作：0仅核对（默认），1核对并永久取消可证明的原类型3或8执行未知页后收尾，2恢复原拣货预检页，3请求停止原整轮的新页领取。
     */
    @NotNull
    @Min(0)
    @Max(3)
    @ApiModelProperty(value = "0只读核对；1核对收尾，可永久封存类型3或8/mode1/status5/实际step1未知页；2恢复原拣货预检页；3持久化请求停止整轮新页领取，需reason，不代表已关闭",
            allowableValues = "0,1,2,3", example = "0")
    private Integer action = 0;

    /**
     * 仅恢复原预检页时必填，必须与重新核对的证据摘要相同；直接收尾不使用此字段。
     */
    @Size(max = 64)
    @ApiModelProperty("仅action=2时提交上次核对返回的evidenceDigest；action=1无需传入，兼容旧请求但不使用")
    private String expectedDigest;

    /**
     * 人工收尾或恢复原因，action=1、2或3时必填，最多500字符。
     */
    @Size(max = 500)
    @ApiModelProperty("人工操作原因，action=1、2或3时必填且不可空白，最多500字符")
    private String reason;
}
