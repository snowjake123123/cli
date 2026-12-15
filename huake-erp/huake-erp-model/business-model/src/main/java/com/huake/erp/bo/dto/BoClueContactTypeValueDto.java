package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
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
import java.time.LocalDateTime;

/**
 * @Author: rex
 * @Description: 联系人联系方式字段值关联表 Dto
 * @Date: 2025-03-06
 */
@ApiModel("联系人联系方式字段值关联表 Dto")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueContactTypeValueDto extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -429621121880385825L;

    /**
     * 主键
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;

    /**
     * 模块名称
     */
    @ApiModelProperty(name = "moduleName", value = "模块名称")
    private String moduleName;

    /**
     * 联系方式id-辅助资料取值：ContactType
     */
    @ApiModelProperty(name = "auxId", value = "联系方式id-辅助资料取值：ContactType")
    private Long auxId;

    /**
     * 联系方式名称
     */
    @ApiModelProperty(name = "auxName", value = "联系方式名称")
    private String auxName;

    /**
     * 联系方式编码
     */
    @ApiModelProperty(name = "contactTypeCode", value = "联系方式编码")
    private String contactTypeCode;

    /**
     * 联系方式值
     */
    @ApiModelProperty(name = "value", value = "联系方式值")
    private String value;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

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
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueContactTypeValue toEntity() {
        BoClueContactTypeValue entity = new BoClueContactTypeValue();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
