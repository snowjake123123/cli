package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.bo.entity.BoClueBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @Author: rex
 * @Description: Dto
 * @Date: 2025-03-10
 */
@ApiModel("商机线索分配 释放 Dto")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueAllocationReleaseDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 5484951104504782318L;

    @ApiModelProperty(name = "clueIdLits", value = "线索主键id(集合list)")
    private List<Long> clueIdList;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    private Long ownerBy;

    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称")
    private String ownerName;

    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueBase toEntity() {
        BoClueBase entity = new BoClueBase();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
