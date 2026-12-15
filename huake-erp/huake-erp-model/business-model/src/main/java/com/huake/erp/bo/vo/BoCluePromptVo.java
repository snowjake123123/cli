package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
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
import java.time.LocalDateTime;

/**
 * @Author: rex
 * @Description: 线索快捷提示语表 Vo
 * @Date: 2025-03-05
 */
@ApiModel("线索快捷提示语表 Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoCluePromptVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6053527461908021995L;

    /**
     * 主键信息id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;

    /**
     * 提示语内容
     */
    @ApiModelProperty(name = "promptContent", value = "提示语内容")
    private String promptContent;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
    private LocalDateTime updateTime;

    /**
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private String createBy;

    /**
     * 更新人
     */
    @ApiModelProperty(name = "updateBy", value = "更新人")
    private String updateBy;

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
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoCluePromptVo fromEntity(BoCluePrompt entity) {
        BoCluePromptVo vo = new BoCluePromptVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }
}
