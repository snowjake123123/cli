package com.huake.erp.model.system.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 服务订单两表（sys_service_order / sys_service_order_item）专用审计基类。
 * 刻意不继承全局 BaseModel、不带 @TableLogic deleteFlag（2026-09-07 用户裁定）：
 * 订单表不参与逻辑删除——草稿删除/明细重写走物理 DELETE，已完成单业务上不可删，
 * 表结构无 delete_flag 列（若实体保留 @TableLogic 字段，MyBatis-Plus 自动 SQL 会引用不存在的列）。
 * 代价：脱离 BaseModel 后 DefaultDbFieldHandler 不再自动填充（其仅认 BaseModel），
 * 审计字段（tenantId/createBy/createTime/updateBy/updateTime）全部由服务层显式赋值。
 *
 * @author 杨海生
 * @since 2026-09-07
 */
@Setter
@Getter
@ToString
public abstract class SrvOrderBaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 租户id（服务订单=目标租户；明细行与单头一致，未选租户草稿为空，2026-09-07 裁定）
     */
    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    /**
     * 创建人（管理端下单用户ID，与 create_user_id 同源）
     */
    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 更新人（仅真实修改时写入，新增留空）
     */
    @ApiModelProperty(value = "更新人", hidden = true)
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
