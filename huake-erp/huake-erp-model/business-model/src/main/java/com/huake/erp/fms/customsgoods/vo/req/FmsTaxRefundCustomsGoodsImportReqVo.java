package com.huake.erp.fms.customsgoods.vo.req;

import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 货物报关单导入校验请求（{@code /importBatch}、{@code /importSingle} 纯校验阶段使用）。
 * <p>
 * 导入模式由调用接口区分：{@code /importBatch} 批量、{@code /importSingle} 单一；
 * 原件导入入参不同构（原件文件 + 匹配范围），使用独立的
 * {@code FmsTaxRefundCustomsGoodsOriginalImportReqVo}（business-service）。
 * 前端先通过文件服务上传文件拿到 SysFile，再将 SysFile 引用随请求提交；本次请求（文件引用）在服务端
 * 缓存（Redis，TTL=确认窗口 630 秒），confirm 阶段无需重传附件（入参为 {@link FmsTaxRefundCustomsGoodsImportConfirmReqVo}）。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Data
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportReqVo", description = "货物报关单导入校验请求")
public class FmsTaxRefundCustomsGoodsImportReqVo {

    @ApiModelProperty(value = "报关数据 Excel 文件列表（SysFile 引用；批量导入 1 个，单一导入多个）")
    private List<SysFile> excelFiles;

    @ApiModelProperty(value = "单证原件文件列表（SysFile 引用，可空；整体导入时传入，≤200 个可含 1 个 zip）")
    private List<SysFile> originalFiles;
}
