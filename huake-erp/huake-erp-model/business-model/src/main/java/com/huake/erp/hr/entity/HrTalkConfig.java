package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 面谈全局配置表（GGXM-2771 重构 B11：留存年限，每租户一行，无配置代码兜底 3 年）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_config")
@ApiModel(value = "HrTalkConfig对象", description = "面谈全局配置表")
public class HrTalkConfig extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 面谈记录保留年限: 1/2/3/4/5 年，默认3
     */
    @TableField("retain_years")
    @ApiModelProperty("面谈记录保留年限: 1/2/3/4/5 年,默认3")
    private Integer retainYears;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
