package com.huake.erp.ad.vo.resp;

import com.huake.erp.common.tools.msg.ImportValidatorResult;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 广告消费台账 Excel 导入返回对象
 * <p>
 * 数据契约对齐系统全局导入弹框（供货商档案导入等）：前端可按 importStatus / importResultList
 * 渲染逐行结果（成功=绿 / 错误=红 / 警示=黄）。
 * <p>
 * 注：本对象置于 business-service 模块，因为 importResultList 复用了 common-tools 的
 * ImportValidatorResult（common-tools 已依赖 business-model，故 business-model 不能再反向依赖 common-tools）。
 *
 * @author 苗朝府
 * @since 2026-08-03
 */
@Getter
@Setter
@ToString
@ApiModel("广告消费台账导入返回对象")
public class AdConsumptionImportRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("导入是否整体成功（存在必填缺失的错误行时为 false）")
    private Boolean importStatus;

    @ApiModelProperty("逐行导入结果")
    private List<ImportValidatorResult> importResultList;

    @ApiModelProperty("成功条数")
    private Integer successCount = 0;

    @ApiModelProperty("警示（渠道/店铺不匹配，跳过）条数")
    private Integer warnCount = 0;

    @ApiModelProperty("错误（必填缺失/格式错误，整行跳过）条数")
    private Integer errorCount = 0;

    @ApiModelProperty("进度（同步导入固定 100）")
    private Integer progress = 100;

    @ApiModelProperty("是否结束（同步导入固定 true）")
    private Boolean isEnd = true;

    @ApiModelProperty("导入任务ID（同步导入为空）")
    private String taskId = "";

    @ApiModelProperty("失败数据下载地址（同步导入为空，前端直接内联展示结果）")
    private String url = "";
}
