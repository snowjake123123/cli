package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产领用单列表提交入参：列表上直接点提交时前端没有表单数据，只带主键与流程 id，
 * 必填与数据完整性一律由服务端按库里的行判定。
 * <p>
 * 与详情页的整单提交分开成两个端点，口径与采购单一致（见 {@code AssetPurchaseListSubmitVo}）。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveListSubmitVo", description = "资产领用单列表提交入参")
public class AssetReceiveListSubmitVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "资产领用单id", required = true)
    private Long receiveOrderId;

    @ApiModelProperty(value = "审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）", required = true)
    private Long instanceId;
}
