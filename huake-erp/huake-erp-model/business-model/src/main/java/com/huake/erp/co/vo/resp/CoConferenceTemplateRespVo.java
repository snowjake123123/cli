package com.huake.erp.co.vo.resp;

import com.huake.erp.co.entity.CoConferenceTemplate;
import com.huake.erp.co.entity.CoConferenceTemplateUserDept;
import com.huake.erp.co.entity.CoConferenceTemplateVisible;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 会议模板保存入参
 *
 * @author lw
 * @date 2024/10/29
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "CoConferenceTemplateRespVo", description = "会议模板详情反参")
public class CoConferenceTemplateRespVo extends CoConferenceTemplate {
    /**
     * 会议参会人列表
     */
    @ApiModelProperty("会议参会人列表")
    private List<CoConferenceTemplateUserDept> templateUserDepts;
    /**
     * 可见范围列表
     */
    @ApiModelProperty("可见范围列表")
    private List<CoConferenceTemplateVisible> templateVisibles;

    /**
     * 周期组件
     */
    @ApiModelProperty("周期组件")
    private SysScheduleRule scheduleRule;

    /**
     * 文件信息
     */
    @ApiModelProperty("文件信息")
    private List<BizFileResp> files;


    @ApiModelProperty("编辑权限")
    private Boolean editPermission;
}
