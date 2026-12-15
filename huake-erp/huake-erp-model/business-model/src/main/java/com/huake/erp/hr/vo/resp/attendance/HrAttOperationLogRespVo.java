package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 操作日志查询响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("操作日志查询响应")
public class HrAttOperationLogRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("模块：1基础设置 2考勤组 3班次设置 4假期设置 5加班规则 6节假日 7防作弊")
    private Integer module;

    @ApiModelProperty("模块名称")
    private String moduleName;

    @ApiModelProperty("动作：1新增 2修改 3删除 4启用 5停用 6解绑")
    private Integer action;

    @ApiModelProperty("动作名称")
    private String actionName;

    @ApiModelProperty("对象类型")
    private Integer targetType;

    @ApiModelProperty("对象ID")
    private Long targetId;

    @ApiModelProperty("对象名称快照")
    private String targetName;

    @ApiModelProperty("操作摘要")
    private String summary;

    @ApiModelProperty(hidden = true)
    private String changeJson;

    @ApiModelProperty("变更项列表")
    private List<ChangeItemVo> changeItems;

    @ApiModelProperty("生效方式：1立即 2次日")
    private Integer effectiveMode;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人姓名快照")
    private String operatorName;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;

    /**
     * 变更项。
     */
    @Getter
    @Setter
    @ApiModel("变更项")
    public static class ChangeItemVo {
        @ApiModelProperty("变更项名称")
        private String item;
        @ApiModelProperty("修改前")
        private String before;
        @ApiModelProperty("修改后")
        private String after;
    }
}
