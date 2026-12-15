package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueOperateLog;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索日志表 Dto
 * @Date: 2025-03-05
 */
@ApiModel("线索日志表 Dto")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueOperateLogDto extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3904226335628194009L;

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
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 操作类型
     */
    @ApiModelProperty(name = "operateType", value = "操作类型")
    private String operateType;

    /**
     * 字段名称
     */
    @ApiModelProperty(name = "fieldName", value = "字段名称")
    private String fieldName;

    /**
     * 修改前值
     */
    @ApiModelProperty(name = "beforeEdit", value = "修改前值")
    private String beforeEdit;

    /**
     * 修改后值
     */
    @ApiModelProperty(name = "afterEdit", value = "修改后值")
    private String afterEdit;

    /**
     * 操作人id
     */
    @ApiModelProperty(name = "operateBy", value = "操作人id")
    private Long operateBy;

    /**
     * 操作人
     */
    @ApiModelProperty(name = "operateName", value = "操作人")
    private String operateName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;

    /**
     * 组织id
     */
   /* @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;*/

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    /**
     * 线索ids
     */
    @ApiModelProperty(name = "clueIds", value = "线索ids")
    private List<Long> clueIds;

    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueOperateLog toEntity() {
        BoClueOperateLog entity = new BoClueOperateLog();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
