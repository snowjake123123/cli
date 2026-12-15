package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产入库单列表提交入参：列表上直接点提交时前端没有表单数据，只带主键与流程 id，
 * 必填与数据完整性一律由服务端按库里的行判定（见 {@code AssetEntryOrderService#listSubmitEntryOrder}），
 * 件级 SN 行也在这条链路上按入库数量补齐。
 * <p>
 * 与详情页的整单提交（{@link AssetEntryOrderReqVo}）分开成两个端点，理由同采购单。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryListSubmitVo", description = "资产入库单列表提交入参")
public class AssetEntryListSubmitVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "资产入库单id", required = true)
    private Long entryId;

    @ApiModelProperty(value = "审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）", required = true)
    private Long instanceId;
}
