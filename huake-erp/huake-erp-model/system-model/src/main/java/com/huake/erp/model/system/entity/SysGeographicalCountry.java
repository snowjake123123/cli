package com.huake.erp.model.system.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 国家表(SysGeographicalCountry)实体类
 *
 * @author kimi
 * @since 2023-02-20
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_geographical_country")
@ApiModel(value = "SysGeographicalCountry", description = "国家表-实体类")
public class SysGeographicalCountry implements Serializable {

    @Serial
    private static final long serialVersionUID = 187059964194753643L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Integer continentId;
    /**
     * 地区代码
     */
    @ApiModelProperty("地区代码")
    private String code;
    /**
     * 名称
     */
    @ApiModelProperty("名称")
    private String name;

    private String fullName;

    private String cname;

    private String fullCname;

    private String lowerName;

    private String timeZone;

    private String remark;
}

