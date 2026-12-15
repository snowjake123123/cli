package com.huake.erp.fms.customsgoods.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单单证导入整体校验响应（校验面板数据源，不写库，R-03b）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportCheckRespVo", description = "货物报关单单证导入整体校验响应")
public class FmsTaxRefundCustomsGoodsImportCheckRespVo {

    @ApiModelProperty("校验任务 ID")
    private String taskId;

    @ApiModelProperty("错误列表，该行/该文件不导入")
    private List<Item> errors;

    @ApiModelProperty("警示列表，不阻断导入")
    private List<Item> warns;

    @ApiModelProperty("与组织内已有数据重复列表（needConfirm=true 时展示，用户选择覆盖/跳过策略后调 /import/confirm 二次确认）")
    private List<Duplicate> duplicates;

    @ApiModelProperty("原件识别匹配结果列表")
    private List<OriginalMatch> originalMatches;

    @ApiModelProperty("校验统计")
    private Statistics statistics;

    /**
     * 错误/警示条目。
     */
    @Getter
    @Setter
    public static class Item {

        @ApiModelProperty("作用范围：ROW-批量模板数据行，FILE-单一导入文件")
        private String scope;

        @ApiModelProperty("行号，批量导入时使用")
        private Integer rowNumber;

        @ApiModelProperty("文件名，单一导入/原件导入时使用")
        private String fileName;

        @ApiModelProperty("错误/警示码，i18n key")
        private String code;

        @ApiModelProperty("错误/警示说明")
        private String msg;
    }

    /**
     * 库内重复数据条目。
     */
    @Getter
    @Setter
    public static class Duplicate {

        @ApiModelProperty("重复的报关单号")
        private String customsNo;

        @ApiModelProperty("重复来源，如文件第 2 行 / 文件名")
        private String from;
    }

    /**
     * 原件识别匹配条目。
     */
    @Getter
    @Setter
    public static class OriginalMatch {

        @ApiModelProperty("原件文件名")
        private String fileName;

        @ApiModelProperty("识别出的报关单号，未识别为 null")
        private String customsNo;

        @ApiModelProperty("是否匹配成功：识别成功且命中库内为 true")
        private Boolean matched;
    }

    /**
     * 校验统计。
     */
    @Getter
    @Setter
    public static class Statistics {

        @ApiModelProperty("总行数/总文件数")
        private Integer totalRows;

        @ApiModelProperty("有效行数/文件数")
        private Integer validRows;

        @ApiModelProperty("重复数据条数")
        private Integer duplicateCount;
    }
}
