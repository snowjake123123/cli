package com.huake.erp.fms.customsgoods.vo.resp;

import com.huake.erp.common.tools.msg.ImportValidatorResult;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单导入校验报告响应（{@code POST /importBatch} 纯校验返回，永不写库）。
 * <p>
 * 前端据此渲染校验面板（checkResults 按 state 过滤：ERROR/WARN 逐条、NORMAL 汇总），
 * 用户确认后携带 confirmTicket 调 {@code /importBatch/confirm} 执行导入（该接口才返回 ImportProcess/taskId）。
 * needConfirm=true 表示与组织内已有数据重复（confirm 时必须选择覆盖/跳过策略），false 表示无重复
 * （confirm 直接执行）；两种情况均需调 confirm 才会导入。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportValidateRespVo", description = "货物报关单导入校验报告")
public class FmsTaxRefundCustomsGoodsImportValidateRespVo {

    @ApiModelProperty("是否与组织内已有数据重复：true=confirm 时必须选择覆盖/跳过策略；false=无重复，confirm 直接执行；两种情况均需调 confirm 才会导入")
    private Boolean needConfirm;

    @ApiModelProperty("二次确认窗口剩余秒数（前端倒计时用，超时后 confirm 将被拒绝需重新校验）")
    private Integer needConfirmExpireSeconds;

    @ApiModelProperty("一次性确认凭证（前端缓存并在 confirm 请求的 confirmTicket 中回传；他人重新校验会使本凭证自动失效）")
    private String confirmTicket;

    @ApiModelProperty("总数据量（批量=总行数，单一=总文件数）")
    private Integer totalRows;

    @ApiModelProperty("可正确导入数据数（剔除行级错误/文件内重复组/跳过文件后）")
    private Integer validRows;

    @ApiModelProperty("异常数据数（行级错误 + 进出口标志异常跳过）")
    private Integer abnormalCount;

    @ApiModelProperty("与组织内已有数据的重复票据数")
    private Integer duplicateCount;

    @ApiModelProperty("与组织内已有数据重复列表（needConfirm=true 时展示：报关单号 + 来源行号/文件名）")
    private List<FmsTaxRefundCustomsGoodsImportCheckRespVo.Duplicate> duplicates;

    @ApiModelProperty("原件识别匹配结果（整体导入携带原件时返回，展示识别报关单号与匹配情况）")
    private List<FmsTaxRefundCustomsGoodsImportCheckRespVo.OriginalMatch> originalMatches;

    @ApiModelProperty("校验面板数据（ImportValidatorResult：state 区分 ERROR/WARN/NORMAL；批量按 rowNumber 定位行，单一按 fileName 定位文件；含校验汇总 NORMAL 条目）")
    private List<ImportValidatorResult> checkResults;

    @ApiModelProperty("错误标注 Excel 下载地址（存在行级错误时生成：原模板数据 + 末列红色错误信息，修正后可重新上传；无行级错误为 null）")
    private String errorExcelUrl;

    @ApiModelProperty("错误标注 Excel 文件名（原文件名_时间戳.xlsx）")
    private String errorExcelName;
}
