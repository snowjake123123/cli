package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 入库提醒单仓库接收人实体类
 *
 * @author
 * @since 2025-04-18
 */
@Getter
@Setter
@TableName("biz_inventory_reminder_recipient")
@ApiModel(value = "入库提醒单仓库接收人实体类")
public class BizInventoryReminderRecipient extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5897565050512587505L;

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "入库提醒单id")
    private Long noticeId;

    /**
     * 仓库接收人id
     */
    @ApiModelProperty(value = "仓库接收人id", notes = "自动检索员工名录")
    private Long recipientId;

    /**
     * 仓库接收人名称
     */
    @ApiModelProperty(value = "仓库接收人名称")
    private String recipientName;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
