package com.huake.erp.model.system.vo.resp;


import com.huake.erp.model.system.entity.SysParamSetting;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-04-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysModuleParamSettingVo", description = "设置项信息")
public class SysModuleParamSettingVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -51189859270548940L;

    @ApiModelProperty(value = "菜单名称")
    private String menuName;

    @ApiModelProperty(value = "菜单名称国际化key")
    private String menuKey;

    @ApiModelProperty(value = "设置项信息")
    private List<SysParamSetting> paramSettings;

}
