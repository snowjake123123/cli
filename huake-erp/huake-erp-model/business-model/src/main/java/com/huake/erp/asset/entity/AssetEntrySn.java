package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 入库件级SN（逐件建档+幂等）
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_entry_sn")
@ApiModel(value = "AssetEntrySn对象", description = "入库件级SN（逐件建档+幂等）")
public class AssetEntrySn implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
    * asset_entry_order.entry_id
    */
    @ApiModelProperty(value = "asset_entry_order.entry_id")
    @TableField("entry_id")
    private Long entryId;

    /**
    * asset_entry_detail.entry_detail_id
    */
    @ApiModelProperty(value = "asset_entry_detail.entry_detail_id")
    @TableField("entry_detail_id")
    private Long entryDetailId;

    /**
    * 行内第几件（1 起）；回显按 seq 有序拼逗号串
    */
    @ApiModelProperty(value = "行内第几件（1 起）；回显按 seq 有序拼逗号串")
    @TableField("seq")
    private Integer seq;

    /**
    * 本件 SN；空串=无SN件（不做唯一性校验），历史数据为 NULL
    */
    @ApiModelProperty(value = "本件 SN；空串=无SN件（不做唯一性校验），历史数据为 NULL")
    @TableField("sn")
    private String sn;

    /**
    * 生成档案 asset_info.asset_id；非空=已建档（幂等标记）
    */
    @ApiModelProperty(value = "生成档案 asset_info.asset_id；非空=已建档（幂等标记）")
    @TableField("asset_id")
    private Long assetId;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField("create_time")
    private Date createTime;


}
