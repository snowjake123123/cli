package com.huake.erp.co.vo.req;

import com.huake.erp.co.entity.CoConferenceRelatedItems;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 会议管理新增/修改请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议管理新增、修改请求参数实体类")
public class CoConferenceUpsertVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6896908543290219315L;

    @Valid
    @ApiModelProperty("会议")
    private CoConferenceBaseInfoVo conferenceBaseInfoVo;

    @ApiModelProperty("会议纪要 /会议决议 /智能转写 /智能纪要")
    private List<CoConferenceRelatedItems> conferenceRelatedItems;

    @ApiModelProperty("参会人员信息")
    private Conferee confereeInfos;

    @ApiModelProperty("参会部门信息")
    private ParticipatingDept participatingDepts;

    @ApiModelProperty("关联的任务、计划、目标集合")
    private List<DownListVo> relatedItems;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("true 保存并通知 false 仅保存")
    private Boolean isNotify;


    @Getter
    @Setter
    public static class Conferee {

        @ApiModelProperty("新增的参会人员id集合")
        private List<ConfereeInfo> addUserInfos;

        @ApiModelProperty("删除的参会人员id集合")
        private List<Long> delUserIds;

    }

    @Getter
    @Setter
    public static class ConfereeInfo {

        @ApiModelProperty("新增的参会人员id集合")
        private Long userId;

        @ApiModelProperty("删除的参会人员id集合")
        private String realName;
    }

    @Getter
    @Setter
    public static class ParticipatingDept {

        @ApiModelProperty("新增的参会部门id集合")
        private List<Long> addDeptIds;

        @ApiModelProperty("删除的参会部门id集合")
        private List<Long> delDeptIds;
    }

}
