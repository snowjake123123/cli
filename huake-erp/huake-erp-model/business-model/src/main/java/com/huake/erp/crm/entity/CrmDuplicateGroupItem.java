package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重复客户冲突组明细(crm_duplicate_group_item)
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@TableName("crm_duplicate_group_item")
@ApiModel(value = "CrmDuplicateGroupItem", description = "重复客户冲突组明细")
public class CrmDuplicateGroupItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "item_id", type = IdType.ASSIGN_ID)
    private Long itemId;

    @ApiModelProperty("关联冲突组ID")
    private Long groupId;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("忽略标签：0=无, 1=已忽略, 2=曾忽略")
    private Integer ignoreTag;
}
