package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import com.huake.erp.model.base.annotation.FieldComparison;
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
 * @Description: 联系人联系方式字段值关联表 Vo
 * @Date: 2025-03-06
 */
@ApiModel("联系人联系方式字段值关联表 Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueContactTypeValueVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7596319233620550866L;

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
    @FieldComparison(valueName = "联系方式")
    @ApiModelProperty(name = "value", value = "联系方式值")
    private String value;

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
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueContactTypeValueVo fromEntity(BoClueContactTypeValue entity) {
        BoClueContactTypeValueVo vo = new BoClueContactTypeValueVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }
}
