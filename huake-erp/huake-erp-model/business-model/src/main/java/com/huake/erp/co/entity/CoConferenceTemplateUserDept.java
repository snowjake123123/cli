package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 会议模板参会部门或人员关联信息实体类
 *
 * @author lw
 * @date 2024/03/03
 */
@Data
@TableName("co_conference_template_user_dept")
@ApiModel(value = "CoConferenceTemplateUserDept", description = "会议模板参会人员关联信息实体类")
public class CoConferenceTemplateUserDept implements Serializable {

    @Serial
    private static final long serialVersionUID = -6052422813644742642L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("id")
    private Long id;

    /**
     * 任务模板id
     */
    @ApiModelProperty("任务模板id")
    private Long templateId;

    @TableField("user_id")
    @ApiModelProperty("用户id")
    private Long userId;

    @TableField("user_name")
    @ApiModelProperty("用户名称")
    private String userName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}
