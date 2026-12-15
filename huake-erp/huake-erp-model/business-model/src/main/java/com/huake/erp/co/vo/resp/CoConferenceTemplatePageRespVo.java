package com.huake.erp.co.vo.resp;

import com.huake.erp.co.entity.CoConferenceTemplate;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 会议模板分页返回数据
 *
 * @author lw
 * @since 2025-03-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoConferenceTemplatePageRespVo", description = "会议模板分页返回数据")
public class CoConferenceTemplatePageRespVo extends CoConferenceTemplate implements Serializable {

    @ApiModelProperty("参会人员部门")
    private String confereeDept;
    /**
     * 参与人名称
     */
    @ApiModelProperty("参会人员名称")
    private String confereeName;

    @ApiModelProperty("参会人员id集合")
    private List<Long> templateUserDepts;
}
