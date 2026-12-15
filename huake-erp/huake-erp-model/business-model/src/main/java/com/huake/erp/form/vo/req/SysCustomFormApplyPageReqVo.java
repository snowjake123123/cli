package com.huake.erp.form.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;
/**
 * 自定义表单申请列表分页查询请求参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysCustomFormApplyPageReqVo", description = "我的申请分页查询入参")
public class SysCustomFormApplyPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单历史版本ID")
    private Long formId;

    /**
     * 仅后端内部使用的真实表单ID
     */
    private Long actualFormId;

    @ApiModelProperty("申请人ID")
    private Long preparedBy;

    @ApiModelProperty("申请人ID列表")
    private List<Long> preparedByList;

    @ApiModelProperty("申请人所属部门ID")
    private Long deptId;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期开始")
    private Date billDateStart;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期结束")
    private Date billDateEnd;

    @ApiModelProperty("申请类型 1-我的申请 2-团队申请")
    private Integer applyType;

    @ApiModelProperty("单据状态列表")
    private List<Integer> billStatusList;

    @ApiModelProperty("审核状态列表")
    private List<Integer> flowStateList;

    @ApiModelProperty("单据日期排序 1-升序 2-降序")
    private Integer billDateSort;

    @ApiModelProperty("创建时间排序 1-升序 2-降序")
    private Integer createTimeSort;
}
