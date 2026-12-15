package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 字段变更日志时间线响应VO
 * 用于按年份分组展示操作日志
 *
 * @author xiaokang
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "FieldChangeLogTimelineRespVo", description = "字段变更日志时间线响应")
public class FieldChangeLogTimelineRespVo {

    @ApiModelProperty("时间线数据（按年份分组），key为年份如\"2025\"，value为该年份的日志记录列表")
    private Map<String, List<TimelineYearItem>> timeline;

    /**
     * 年份下的时间线项
     */
    @Data
    @ApiModel(value = "TimelineYearItem", description = "年份下的时间线项")
    public static class TimelineYearItem {

        @ApiModelProperty("日期（MM-dd格式），如\"12-23\"")
        private String date;

        @ApiModelProperty("时间（HH:mm格式），如\"10:15\"")
        private String time;

        @ApiModelProperty("批次ID（同一次操作的所有字段变更使用相同的批次ID）")
        private String batchId;

        @ApiModelProperty("操作类型（UPDATE/CREATE/DELETE/SUBMIT/APPROVE/CANCEL）")
        private String actionType;

        @ApiModelProperty("行为标题（如：修改了单据基本信息）")
        private String actionTitle;

        @ApiModelProperty("操作人ID")
        private Long operatorId;

        @ApiModelProperty("操作人姓名")
        private String operatorName;

        @ApiModelProperty("从表记录标识符（如产品名称）")
        private String detailIdentifier;

        @ApiModelProperty(value = "从表记录标识符枚举")
        private String detailIdentifierEnum;

        @ApiModelProperty("变更详情列表")
        private List<ChangeDetail> changes;
    }

    /**
     * 变更详情
     */
    @Data
    @ApiModel(value = "ChangeDetail", description = "变更详情")
    public static class ChangeDetail {

        @ApiModelProperty("字段key")
        private String fieldKey;

        @ApiModelProperty("字段标签")
        private String fieldLabel;

        @ApiModelProperty("字段标签国际化key")
        private String fieldLabelI18n;

        @ApiModelProperty("字段类型")
        private String fieldType;

        @ApiModelProperty("旧值")
        private String oldValue;

        @ApiModelProperty("新值")
        private String newValue;

        @ApiModelProperty("旧值显示文本")
        private String oldValueDisplay;

        @ApiModelProperty("新值显示文本")
        private String newValueDisplay;

        @ApiModelProperty("变更描述")
        private String changeDescription;

        @ApiModelProperty("枚举类型")
        private String enumType;
    }
}
