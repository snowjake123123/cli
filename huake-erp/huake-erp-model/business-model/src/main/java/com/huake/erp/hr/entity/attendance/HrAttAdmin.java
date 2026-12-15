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
 * 行政考勤管理员。
 *
 * <p>名单式维护：前端每次提交最新一批管理员，后端整体替换。
 * 姓名、账号状态均实时关联 sys_user 回显，本表不做快照冗余；
 * 表无 delete_flag，自声明全部字段。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_admin")
@ApiModel("行政考勤管理员")
public class HrAttAdmin implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 管理员用户ID
     */
    @ApiModelProperty("管理员用户ID")
    private Long userId;

    /**
     * 授权来源：1考勤管理员快捷授权 2总经理固有权限
     */
    @ApiModelProperty("授权来源：1考勤管理员快捷授权 2总经理固有权限")
    private Integer grantSource;

    /**
     * 创建人ID
     */
    @ApiModelProperty("创建人ID")
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /**
     * 修改人ID
     */
    @ApiModelProperty("修改人ID")
    private Long updateBy;

    /**
     * 修改时间
     */
    @ApiModelProperty("修改时间")
    private Date updateTime;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
