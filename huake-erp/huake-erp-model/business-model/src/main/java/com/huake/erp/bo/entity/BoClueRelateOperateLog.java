package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * @Author: rex
 * @Description: 日志记录线索关联表 Entity
 * @Date: 2025-03-28
 */
@ApiModel("日志记录线索关联表 Entity")
@Setter
@Getter
@ToString(callSuper = true)
@TableName("bo_clue_relate_operateLog")
@Accessors(chain = true)
public class BoClueRelateOperateLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 4286420843078507476L;

    /**
     * 记录id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "记录id")
    private Long id;

    /**
     * 线索id
     */
    @ApiModelProperty(name = "clueId", value = "线索id")
    private Long clueId;

    /**
     * bo_clue_operate_record日志表id
     */
    @ApiModelProperty(name = "operateRecordId", value = "bo_clue_operate_record日志表id")
    private Long operateRecordId;
}
