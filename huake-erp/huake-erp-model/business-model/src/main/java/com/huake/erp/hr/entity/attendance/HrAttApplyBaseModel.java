package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 行政考勤申请实体公共基础模型。
 *
 * <p>复用系统 BaseModel 的租户和审计字段，并补充申请组表共有的主键、组织字段；
 * 具体实体通过 TableName 排除实际表中不存在的字段。</p>
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Getter
@Setter
public abstract class HrAttApplyBaseModel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 7329159267163906551L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
}
