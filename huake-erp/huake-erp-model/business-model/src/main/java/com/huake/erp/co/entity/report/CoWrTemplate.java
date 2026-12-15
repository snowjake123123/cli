package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-报告模板
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_template")
@ApiModel(value = "CoWrTemplate对象", description = "工作报告中心-报告模板")
@Setter
@Getter
public class CoWrTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 模板ID
     */
    @TableId(value = "template_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("模板ID")
    private Long templateId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 模板名称（≤50；同报告类型内不重名）
     */
    @ApiModelProperty("模板名称")
    private String templateName;

    /**
     * 报告类型：1日报 2周报 3月报 4季度复盘 5年度述职（保存后不可改）
     */
    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    /**
     * 状态：0停用 1启用
     */
    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    /**
     * 当前发布版本号（首次启用发布 v1）
     */
    @ApiModelProperty("当前发布版本号")
    private Integer currentVersion;

    /**
     * 乐观锁版本
     */
    @Version
    @ApiModelProperty("乐观锁版本")
    private Integer version;

    /**
     * 创建人姓名
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;
}
