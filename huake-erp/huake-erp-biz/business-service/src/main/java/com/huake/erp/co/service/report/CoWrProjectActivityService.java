package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrProjectActivityMapper;
import com.huake.erp.co.dao.report.CoWrProjectMapper;
import com.huake.erp.co.entity.report.CoWrProject;
import com.huake.erp.co.entity.report.CoWrProjectActivity;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.vo.req.report.CoWrProjectAttachmentReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectCommentReqVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectActivityRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 工作报告中心-项目方案动态/评论/附件服务
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Slf4j
@Service
public class CoWrProjectActivityService extends ServiceImpl<CoWrProjectActivityMapper, CoWrProjectActivity> {

    /**
     * 评论最大长度
     */
    private static final int COMMENT_MAX_LENGTH = 2000;

    @Resource
    private CoWrProjectMapper coWrProjectMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Resource
    private CoWrLogService coWrLogService;

    /**
     * 记录项目方案动态
     *
     * @param project 项目方案
     * @param type    动态类型 1提交审批 2撤回 3评论 4更新实施状态
     * @param content 内容
     */
    public void recordActivity(CoWrProject project, Integer type, String content) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProjectActivity activity = new CoWrProjectActivity();
        activity.setProjectId(project.getProjectId());
        activity.setOrgId(project.getOrgId());
        activity.setActivityType(type);
        activity.setOperatorId(simpleUser == null ? null : simpleUser.getUserId());
        activity.setOperatorName(simpleUser == null ? "系统" : simpleUser.getRealName());
        activity.setContent(content);
        save(activity);
    }

    /**
     * 动态时间线
     *
     * @param projectId 项目方案ID
     * @return 动态列表（扁平，前端构建树）
     */
    public BaseResult<List<CoWrProjectActivityRespVo>> timeline(Long projectId) {
        CoWrProject project = coWrProjectMapper.selectById(projectId);
        if (project == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
        }
        List<CoWrProjectActivity> activities = list(new LambdaQueryWrapper<CoWrProjectActivity>()
                .eq(CoWrProjectActivity::getProjectId, projectId)
                .orderByAsc(CoWrProjectActivity::getCreateTime));
        List<CoWrProjectActivityRespVo> result = new ArrayList<>(activities.size());
        for (CoWrProjectActivity activity : activities) {
            CoWrProjectActivityRespVo vo = new CoWrProjectActivityRespVo();
            vo.setId(activity.getActivityId());
            vo.setParentId(activity.getParentId());
            vo.setActivityType(activity.getActivityType());
            vo.setActivityTypeName(activityTypeName(activity.getActivityType()));
            vo.setCommentType(Objects.equals(activity.getActivityType(), 3) ? 2 : 1);
            vo.setContent(activity.getContent());
            vo.setOperatorId(activity.getOperatorId());
            vo.setOperatorName(activity.getOperatorName());
            vo.setCreateBy(activity.getOperatorId());
            vo.setCreateTime(activity.getCreateTime());
            result.add(vo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增评论/回复
     *
     * @param reqVo 评论参数
     * @return 动态ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> comment(CoWrProjectCommentReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProject project = coWrProjectMapper.selectById(reqVo.getProjectId());
        if (project == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
        }
        if (CharSequenceUtil.isBlank(reqVo.getContent()) || reqVo.getContent().length() > COMMENT_MAX_LENGTH) {
            throw new ServiceException(WrErrorCode.WR_COMMENT_LENGTH_INVALID);
        }
        if (CharSequenceUtil.isNotBlank(reqVo.getClientToken()) && countByToken(reqVo, simpleUser) > 0) {
            return BaseResult.ofSuccess(null);
        }
        CoWrProjectActivity activity = new CoWrProjectActivity();
        activity.setProjectId(project.getProjectId());
        activity.setOrgId(project.getOrgId());
        activity.setActivityType(3);
        activity.setParentId(reqVo.getParentId());
        activity.setOperatorId(simpleUser == null ? null : simpleUser.getUserId());
        activity.setOperatorName(simpleUser == null ? null : simpleUser.getRealName());
        activity.setContent(reqVo.getContent());
        activity.setClientToken(reqVo.getClientToken());
        save(activity);
        return BaseResult.ofSuccess(activity.getActivityId());
    }

    /**
     * 删除评论（仅本人可删，级联删除子回复）
     *
     * @param activityId 动态ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteComment(Long activityId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProjectActivity activity = getById(activityId);
        if (activity == null) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        if (!Objects.equals(simpleUser == null ? null : simpleUser.getUserId(), activity.getOperatorId())) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER);
        }
        remove(new LambdaQueryWrapper<CoWrProjectActivity>()
                .eq(CoWrProjectActivity::getParentId, activityId));
        removeById(activityId);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 项目方案关联项附件列表
     *
     * @param projectId 项目方案ID
     * @return 附件列表
     */
    public BaseResult<List<SysFile>> attachments(Long projectId) {
        if (JHLongUtil.isNullOrZero(projectId)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        return BaseResult.ofSuccess(sysFileRelatedService.queryFilesByObjIdAndType(projectId,
                FileObjTypeEnum.WORK_REPORT_PROJECT_ATTACHMENT.getObjType()));
    }

    /**
     * 新增项目方案关联项附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> addAttachment(CoWrProjectAttachmentReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProject project = coWrProjectMapper.selectById(reqVo.getProjectId());
        if (project == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
        }
        if (CollUtil.isEmpty(reqVo.getFileIds())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        List<SysFile> files = sysFileService.selectFileByFileIds(reqVo.getFileIds());
        sysFileRelatedService.saveRelatedWithFile(files, FileObjTypeEnum.WORK_REPORT_PROJECT_ATTACHMENT.getObjType(),
                project.getProjectId(), project.getTenantId(), project.getOrgId(),
                simpleUser == null ? null : simpleUser.getUserId());
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(), "修改", "新增附件");
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除项目方案关联项附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteAttachment(CoWrProjectAttachmentReqVo reqVo) {
        CoWrProject project = coWrProjectMapper.selectById(reqVo.getProjectId());
        if (project == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
        }
        if (CollUtil.isEmpty(reqVo.getFileIds())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        sysFileRelatedService.deleteRelatedByIds(reqVo.getFileIds(), project.getProjectId(),
                FileObjTypeEnum.WORK_REPORT_PROJECT_ATTACHMENT.getObjType());
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(), "修改", "删除附件");
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 动态类型名称
     *
     * @param type 动态类型
     * @return 名称
     */
    private String activityTypeName(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case 1 -> "提交审批";
            case 2 -> "撤回审批";
            case 3 -> "评论";
            case 4 -> "更新实施状态";
            default -> null;
        };
    }

    /**
     * 评论幂等计数
     *
     * @param reqVo      评论参数
     * @param simpleUser 当前登录人
     * @return 数量
     */
    private long countByToken(CoWrProjectCommentReqVo reqVo, SimpleUserInfo simpleUser) {
        return count(new LambdaQueryWrapper<CoWrProjectActivity>()
                .eq(CoWrProjectActivity::getProjectId, reqVo.getProjectId())
                .eq(CoWrProjectActivity::getOperatorId, simpleUser == null ? null : simpleUser.getUserId())
                .eq(CoWrProjectActivity::getClientToken, reqVo.getClientToken()));
    }
}
