package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 省州查询接收
 *
 * @author kimi
 * @since 2023-12-28
 **/
@Getter
@Setter
@TableName(value = "sys_geographical_state")
@ApiModel(value = "SysGeographicalProvince", description = "省州实体")
public class SysGeographicalProvince implements Serializable {

    @Serial
    private static final long serialVersionUID = -7777628706803053345L;

    /**
     * id
     */
    private Long id;
    private String name;
    private String cname;
    private String lowerName;
    private String code;
    private String codeFull;
    private Long countryId;
    private Long areaId;
    private Integer stateType;
}
