package com.huake.erp.bo.dto;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoCluePrompt;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 线索快捷提示语表 Dto
 * @Date: 2025-03-05
 */
@ApiModel("线索快捷提示语表 Dto")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoCluePromptDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 6743755791110773793L;

    /**
     * 主键信息id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;

    /**
     * 提示语内容
     */
    @ApiModelProperty(name = "promptContent", value = "提示语内容")
    private String promptContent;

    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer isDefault;
    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
    private Date updateTime;

    /**
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private Long createBy;

    /**
     * 更新人
     */
    @ApiModelProperty(name = "updateBy", value = "更新人")
    private Long updateBy;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoCluePrompt toEntity() {
        BoCluePrompt entity = new BoCluePrompt();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
