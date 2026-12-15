package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤操作日志（考勤设置变更审计）。
 *
 * <p>事实不可删，不使用 delete_flag。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("hr_att_operation_log")
@ApiModel("行政考勤操作日志")
public class HrAttOperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("模块：1基础设置 2考勤组 3班次设置 4假期设置 5加班规则 6节假日 7防作弊")
    private Integer module;

    @ApiModelProperty("动作：1新增 2修改 3删除 4启用 5停用 6解绑")
    private Integer action;

    @ApiModelProperty("对象类型：1考勤管理员 2考勤组 3班次 4假期类型 5加班规则 6节假日 7防作弊规则 8设备绑定")
    private Integer targetType;

    @ApiModelProperty("对象ID")
    private Long targetId;

    @ApiModelProperty("幂等操作键")
    private String operationKey;

    @ApiModelProperty("对象名称快照")
    private String targetName;

    @ApiModelProperty("操作摘要")
    private String summary;

    @ApiModelProperty("变更项列表JSON")
    private String changeJson;

    @ApiModelProperty("生效方式：1立即 2次日")
    private Integer effectiveMode;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人姓名快照")
    private String operatorName;

    @ApiModelProperty("操作时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
