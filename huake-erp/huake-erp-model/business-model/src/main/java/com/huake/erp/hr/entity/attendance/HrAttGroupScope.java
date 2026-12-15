package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 行政考勤组人员范围明细，支持部门与人员（组织用户）两种对象类型。
 *
 * <p>一行一个声明对象（部门选择即包含全部下级）；两套范围的模式（1全部 2自定义 3无）
 * 在所属组行的 need_punch_scope_mode / no_punch_scope_mode 列上，本表只存
 * 「自定义范围」下的明细行，作用域由 scope_usage（1需要打卡 2无需打卡）区分。</p>
 *
 * <p>跟随所属组行（身份行 status=1 或影子行 status=2），group_id 指向行 id。
 * 表含 delete_flag、update_by/update_time 等公共字段，继承 {@link BaseModel}，org_id 自声明。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName("hr_att_group_scope")
@ApiModel("行政考勤组人员范围明细")
public class HrAttGroupScope extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤组ID（hr_att_group.id）")
    @TableField(exist = false)
    private Long groupId;

    /**
     * 所属不可变组版本，不冗余稳定组ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("范围用途：1需要打卡人员 2无需打卡人员")
    private Integer scopeUsage;

    @ApiModelProperty("对象类型：1部门 2人员（组织用户）")
    private Integer objectType;

    @ApiModelProperty("对象ID（部门ID或组织用户ID）")
    private Long objectId;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
}
