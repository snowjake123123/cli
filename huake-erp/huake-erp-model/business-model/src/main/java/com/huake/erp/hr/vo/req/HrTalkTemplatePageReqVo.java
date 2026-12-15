package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 面谈模板分页查询请求
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTemplatePageReqVo", description = "面谈模板分页查询请求")
public class HrTalkTemplatePageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 启用状态筛选(单值,下拉选模板用): 1 启用 2 禁用 */
    @ApiModelProperty("启用状态筛选(单值,下拉选模板用): 1 启用 2 禁用")
    private Integer enableStatus;

    /** 启用状态筛选(漏斗多选): 1 启用 2 禁用 */
    @ApiModelProperty("启用状态筛选(漏斗多选): 1 启用 2 禁用")
    private List<Integer> enableStatuses;

    /** 面谈场景筛选(漏斗多选): 1-11 */
    @ApiModelProperty("面谈场景筛选(漏斗多选): 1-11")
    private List<Integer> scenes;

    /** 创建人筛选(漏斗多选,按创建人userId) */
    @ApiModelProperty("创建人筛选(漏斗多选,按创建人userId)")
    private List<Long> createBys;

    /** 创建时间筛选起(锚点=创建时间) */
    @ApiModelProperty("创建时间筛选起(锚点=创建时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startDate;

    /** 创建时间筛选止(锚点=创建时间) */
    @ApiModelProperty("创建时间筛选止(锚点=创建时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endDate;

    /** 漏斗关键字是否命中"系统创建"(Service按i18n文案判定,非前端传参) */
    @ApiModelProperty("漏斗关键字是否命中系统创建(Service填充,非前端传参)")
    private Boolean fuzzyQuerySystemCreate;
}
