package com.huake.erp.fms.customsgoods.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 货物报关单导入二次确认请求（{@code /importBatch/confirm}、{@code /importSingle/confirm}）。
 * <p>
 * confirm 是唯一导入入口：校验阶段（{@code /importBatch}、{@code /importSingle}）已将本次导入的
 * 文件引用缓存（Redis，TTL=确认窗口 630 秒），confirm <b>无需重传附件</b>——服务端按缓存引用
 * 重新加载文件解析（以最新库内状态实时判定）。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Data
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportConfirmReqVo", description = "货物报关单导入二次确认请求")
public class FmsTaxRefundCustomsGoodsImportConfirmReqVo {

    @NotBlank(message = "确认凭证不能为空")
    @ApiModelProperty(value = "一次性确认凭证（校验接口响应 confirmTicket 原样回传；超时或被他人重新校验覆盖后失效）", required = true)
    private String confirmTicket;

    @ApiModelProperty(value = "重复数据策略：1-覆盖导入（默认）、2-跳过导入；needConfirm=true 时必选，false 时可不传（默认覆盖导入）", example = "1")
    private Integer duplicateStrategy;
}
