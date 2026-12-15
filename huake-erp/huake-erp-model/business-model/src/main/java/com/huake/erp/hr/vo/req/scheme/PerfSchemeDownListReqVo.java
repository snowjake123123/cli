package com.huake.erp.hr.vo.req.scheme;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-22
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("下拉列表查询参数实体类")
public class PerfSchemeDownListReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -8934874290542022272L;

    @ApiModelProperty("指标分类")
    private List<String> categoryName;

    @ApiModelProperty("考核类型")
    private List<Integer> assessType;

    @ApiModelProperty("指标性质")
    private List<Integer> property;

    @ApiModelProperty("分值类型")
    private Integer type;

    @ApiModelProperty("被考核人id集合")
    private List<Long> userIds;

    @ApiModelProperty("当前操作人")
    private Long createBy;

    @ApiModelProperty("权限id集合")
    private Set<Long> authIds;

    @ApiModelProperty("任务计划权限id集合")
    private Set<Long> currentUserAuthScopeUserIds;

    @ApiModelProperty("任务分类 0：全部 1：我负责的 2我参与的 3我创建的 4抄送我的 5待处理的 " +
            "6进行中的 7已完成的 8已暂停的 9已关闭的")
    private Integer category;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty("指标分类主键id")
    private List<Long> categoryIdList;

}
