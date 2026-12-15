package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-01-11
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysGeographicalAreaChineseStatesVo", description = "中国国家地区详情返参 对象")
public class SysGeographicalAreaChineseStatesVo {

    private Long id;

    private String cname;
    List<SysGeographicalAreaChineseStatesVo> statesVoList;

}
