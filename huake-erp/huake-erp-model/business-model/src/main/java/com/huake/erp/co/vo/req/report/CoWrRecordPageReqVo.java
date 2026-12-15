package com.huake.erp.co.vo.req.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-报告分页查询参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoWrRecordPageReqVo", description = "工作报告中心-报告分页查询参数")
public class CoWrRecordPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("数据范围 MY我 TEAM团队")
    private String scope;

    @ApiModelProperty("视图 MY我提交的 TODO待办")
    private String view;

    @ApiModelProperty("待办分组 ALL全部 TO_REVIEW待审阅 TO_READ待阅读")
    private String todoGroup;

    @ApiModelProperty("状态分组 ALL全部 DRAFT草稿 SUBMITTED已提交 REVIEWED已审阅 ARCHIVED已归档")
    private String statusGroup;

    @ApiModelProperty("状态集合 1草稿 2已提交 3已审阅 4退回修改 5已归档")
    private List<Integer> statuses;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("报告类型集合")
    private List<Integer> reportTypes;

    @ApiModelProperty("日期模式 PERIOD按周期 CREATE按创建时间")
    private String dateMode;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("排序字段 deadline/createdTime")
    private String sortBy;

    @ApiModelProperty("排序方式 asc/desc")
    private String sortType;

    @ApiModelProperty("汇报人ID集合")
    private List<Long> reporterIds;

    @ApiModelProperty("部门ID集合")
    private List<Long> deptIds;

    @ApiModelProperty("审阅人ID集合")
    private List<Long> reviewerIds;

    @ApiModelProperty("抄送人ID集合")
    private List<Long> ccUserIds;

    @ApiModelProperty("提交方式集合 1在线填写 2文件上传")
    private List<Integer> submitModes;

    @ApiModelProperty("漏斗字段类型 reporter汇报人 dept所属部门 reviewer责任审阅人 cc抄送人")
    private String funnelFieldType;

    @ApiModelProperty(value = "角色数据权限用户ID集合", hidden = true)
    private List<Long> authUserIds;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty("导出勾选的记录ID集合（为空则按筛选条件导出）")
    private List<Long> recordIds;
}
