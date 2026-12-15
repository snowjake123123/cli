package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 公告分页查询入参
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("公告分页查询入参")
public class BizOaAnnouncementPageReqVo extends PageVO {

    @ApiModelProperty(value = "搜索关键字(发文编号/标题)")
    private String keyword;

    @ApiModelProperty(value = "内容分类列表(多选) 1制度规范类 2公示通报类 3事务通知类 4文化宣导类")
    private List<Integer> categoryList;

    @ApiModelProperty(value = "紧急程度列表(多选) 1普通 2重要 3紧急")
    private List<Integer> announceLevelList;

    @ApiModelProperty(value = "信息类别列表(多选) 1通知 2公告")
    private List<Integer> noticeAttrList;

    @ApiModelProperty(value = "状态列表(多选) 1草稿 2审核中 3已发布 4待发布 6已归档 7已删除")
    private List<Integer> statusList;

    @ApiModelProperty(value = "PCS流程状态列表(多选)，详见PcsFlowStateEnum")
    private List<Integer> flowStatusList;

    @ApiModelProperty(value = "发布范围列表(多选) 1全体员工 2指定部门 3指定人员 4指定角色")
    private List<Integer> scopeTypeList;

    @ApiModelProperty(value = "创建人ID列表(多选)")
    private List<Long> creatorList;

    @ApiModelProperty(value = "时间类型 1发布时间 2创建时间")
    private Integer timeType;

    @ApiModelProperty(value = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date timeStart;

    @ApiModelProperty(value = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date timeEnd;

    @ApiModelProperty(value = "发布时间排序:asc升序 desc降序(空则先按状态分组再按发布时间倒序)")
    private String publishTimeOrder;

    @ApiModelProperty(value = "创建时间排序:asc升序 desc降序")
    private String createTimeOrder;

    /**
     * 是否仅查当前用户可见(工作台/接收人视角)，管理工作台传false
     */
    @ApiModelProperty(value = "是否仅当前用户可见(工作台使用)", hidden = true)
    private Boolean onlyVisible;

    /**
     * 当前用户ID（后端填充）
     */
    @ApiModelProperty(hidden = true)
    private Long userId;

    /**
     * 当前组织ID（后端填充）
     */
    @ApiModelProperty(hidden = true)
    private Long orgId;

    /**
     * 当前租户ID（后端填充）
     */
    @ApiModelProperty(hidden = true)
    private Long tenantId;

    /**
     * 是否在创建人数据权限之外，补充当前用户已发布接收人范围内的公告。
     */
    @ApiModelProperty(value = "是否补充当前用户接收人公告", hidden = true)
    private Boolean includeRecipientPermission = false;


    private Boolean ignorePermission = false;
}
