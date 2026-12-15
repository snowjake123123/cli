package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.dao.CoPlanManageMapper;
import com.huake.erp.co.dao.CoTaskManageMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.enums.CoConferenceStatusEnum;
import com.huake.erp.co.service.CoPlanManageService;
import com.huake.erp.co.service.CoTaskManageService;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.dao.HrTalkCommentMapper;
import com.huake.erp.hr.dao.HrTalkRelationMapper;
import com.huake.erp.hr.entity.HrTalkComment;
import com.huake.erp.hr.entity.HrTalkRelation;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.enums.HrTalkRelationTypeEnum;
import com.huake.erp.hr.vo.req.HrTalkRelationPageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationCountRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationRespVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.TaskStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 面谈关联项查询 服务实现类（未关联候选按 hr_talk_relation 服务端排除并复用协同办公数据权限口径；
 * 已关联列表实时换算展示字段与负责人；页签数量统计），同会议 related/unrelated 接口族口径
 *
 * @author 杨海生
 * @since 2026-09-18
 */
@Slf4j
@Service
public class HrTalkRelationQueryService {

    /**
     * 未关联候选默认页大小
     */
    private static final int DEFAULT_PAGE_SIZE = 20;

    /**
     * 会议候选默认状态：未开始/待进行/已结束（与会议未关联查询 NORMAL_STATUS_LIST 口径一致）
     */
    private static final List<Integer> NORMAL_CONFERENCE_STATUS_LIST = List.of(
            CoConferenceStatusEnum.NOT_STARTED.getVal(),
            CoConferenceStatusEnum.TOWARD.getVal(),
            CoConferenceStatusEnum.CLOSED.getVal());

    @Resource
    private HrTalkTaskService hrTalkTaskService;

    @Resource
    private HrTalkRelationMapper hrTalkRelationMapper;

    @Resource
    private HrTalkCommentMapper hrTalkCommentMapper;

    @Resource
    private HrTalkRelationLoadService hrTalkRelationLoadService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private CoTaskManageService coTaskManageService;

    @Resource
    private CoTaskManageMapper coTaskManageMapper;

    @Resource
    private CoPlanManageService coPlanManageService;

    @Resource
    private CoPlanManageMapper coPlanManageMapper;

    @Resource
    private CoConferenceMgtMapper coConferenceMgtMapper;

    /**
     * 查询未关联的工作任务候选（服务端排除本面谈已关联任务，复用任务列表数据权限口径）
     *
     * @param reqVo 查询入参（talkId/relationType/keyword/pageNum/pageSize）
     * @return 任务分页
     */
    public Page<CoTaskManagePageRespVo> unrelatedTask(HrTalkRelationPageReqVo reqVo) {
        HrTalkTask task = hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), SecurityUtil.getUser());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 1. 组装任务列表查询条件：数据权限 + 关键字 + 排除已关联（同会议 unrelatedTask）
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        coTaskManageService.handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        pageReqVo.setStates(TaskStateEnum.NORMAL_TASK_LIST);
        if (StringUtils.isNotBlank(reqVo.getKeyword())) {
            pageReqVo.setKeyword(reqVo.getKeyword());
        }
        List<Long> excludeTaskIds = relationIds(task.getId(), HrTalkRelationTypeEnum.TASK.getVal());
        if (CollUtil.isNotEmpty(excludeTaskIds)) {
            pageReqVo.setExcludeTaskIds(excludeTaskIds);
        }
        // 2. 未关联分页查询 + 负责人换算
        Page<CoTaskManagePageRespVo> result = coTaskManageMapper.unrelatedPage(buildPage(reqVo), pageReqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            coTaskManageService.handlePageMainNames(result.getRecords(), user.getOrgId());
        }
        log.info("面谈未关联任务查询完成, talkId={}, keyword={}, total={}", task.getId(), reqVo.getKeyword(), result.getTotal());
        return result;
    }

    /**
     * 查询未关联的工作计划候选（服务端排除本面谈已关联计划，复用计划列表数据权限口径）
     *
     * @param reqVo 查询入参
     * @return 计划分页
     */
    public Page<CoPlanManagePageRespVo> unrelatedPlan(HrTalkRelationPageReqVo reqVo) {
        HrTalkTask task = hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), SecurityUtil.getUser());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 1. 组装计划列表查询条件：数据权限 + 关键字 + 排除已关联（同会议 unrelatedPlan）
        CoPlanManagePageReqVo pageReqVo = new CoPlanManagePageReqVo();
        coPlanManageService.handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        if (StringUtils.isNotBlank(reqVo.getKeyword())) {
            pageReqVo.setKeyword(reqVo.getKeyword());
        }
        List<Long> excludePlanIds = relationIds(task.getId(), HrTalkRelationTypeEnum.PLAN.getVal());
        if (CollUtil.isNotEmpty(excludePlanIds)) {
            pageReqVo.setExcludePlanIds(excludePlanIds);
        }
        // 2. 未关联分页查询 + 负责人换算
        Page<CoPlanManagePageRespVo> result = coPlanManageMapper.unrelatedPage(buildPage(reqVo), pageReqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            coPlanManageService.handlePageMainNames(result.getRecords(), user.getOrgId());
        }
        log.info("面谈未关联计划查询完成, talkId={}, keyword={}, total={}", task.getId(), reqVo.getKeyword(), result.getTotal());
        return result;
    }

    /**
     * 查询未关联的会议记录候选（服务端排除本面谈已关联会议，复用会议列表数据权限口径与默认状态）
     *
     * @param reqVo 查询入参
     * @return 会议分页
     */
    public Page<CoConferencePageVo> unrelatedConference(HrTalkRelationPageReqVo reqVo) {
        HrTalkTask task = hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), SecurityUtil.getUser());
        // 1. 组装会议列表查询条件：权限分页 SQL + 默认正常状态 + 关键字 + 排除已关联（同会议 un/correlation/list）
        CoConferenceReqVo pageReqVo = new CoConferenceReqVo();
        pageReqVo.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        pageReqVo.setCategory(0);
        pageReqVo.setStatuses(NORMAL_CONFERENCE_STATUS_LIST);
        if (StringUtils.isNotBlank(reqVo.getKeyword())) {
            pageReqVo.setRelationKeyWord(reqVo.getKeyword());
        }
        List<Long> excludeConferenceIds = relationIds(task.getId(), HrTalkRelationTypeEnum.CONFERENCE.getVal());
        if (CollUtil.isNotEmpty(excludeConferenceIds)) {
            pageReqVo.setExcludeConferenceIds(excludeConferenceIds);
        }
        // 2. 权限过滤分页查询
        Page<CoConferencePageVo> result = coConferenceMgtMapper.permissionPageList(buildPage(reqVo), pageReqVo);
        log.info("面谈未关联会议查询完成, talkId={}, keyword={}, total={}", task.getId(), reqVo.getKeyword(), result.getTotal());
        return result;
    }

    /**
     * 查询已关联对象列表（按关联类型过滤，实时换算编码/标题/状态/优先级/会议类型/负责人）
     *
     * @param reqVo 查询入参（talkId/relationType）
     * @return 关联对象展示项集合
     */
    public List<HrTalkRelationRespVo> relatedList(HrTalkRelationPageReqVo reqVo) {
        HrTalkTask task = hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), SecurityUtil.getUser());
        List<HrTalkRelation> relations = relationEntities(task.getId(), reqVo.getRelationType());
        List<HrTalkRelationRespVo> result = hrTalkRelationLoadService.buildRelationRespVos(relations, task.getOrgId());
        log.info("面谈已关联列表查询完成, talkId={}, relationType={}, size={}", task.getId(), reqVo.getRelationType(), result.size());
        return result;
    }

    /**
     * 面谈关联项数量统计（页签徽标：动态评论/任务/计划/会议/附件）
     *
     * @param talkId 面谈任务id
     * @return 数量统计
     */
    public HrTalkRelationCountRespVo count(Long talkId) {
        HrTalkTask task = hrTalkTaskService.requireVisibleTask(talkId, SecurityUtil.getUser());
        HrTalkRelationCountRespVo respVo = new HrTalkRelationCountRespVo();
        // 1. 动态评论数（评论与动态同表，徽标口径为全部记录）
        Long commentNum = hrTalkCommentMapper.selectCount(new LambdaQueryWrapper<HrTalkComment>()
                .eq(HrTalkComment::getTalkId, task.getId()));
        respVo.setCommentNum(commentNum != null ? commentNum : 0L);
        // 2. 关联对象按类型计数（一次查询内存分组，单面谈关联量级小）
        List<HrTalkRelation> relations = relationEntities(task.getId(), null);
        respVo.setTaskNum(countByType(relations, HrTalkRelationTypeEnum.TASK.getVal()));
        respVo.setPlanNum(countByType(relations, HrTalkRelationTypeEnum.PLAN.getVal()));
        respVo.setConferenceNum(countByType(relations, HrTalkRelationTypeEnum.CONFERENCE.getVal()));
        // 3. 附件数（面谈附件统一 HR_TALK_FILE，与会议 relatedCount 同口径）
        Long fileNum = fileRelatedSearchService.getFileCountByObjectId(task.getId(), FileObjTypeEnum.HR_TALK_FILE.getObjType());
        respVo.setFileNum(fileNum != null ? fileNum : 0L);
        log.info("面谈关联项数量统计完成, talkId={}", task.getId());
        return respVo;
    }

    /**
     * 校验关联对象是否存在（任务/计划/会议三表按主键查询，逻辑删除行不视为存在）
     *
     * @param relationType 关联类型: 1 工作任务 2 工作计划 3 会议记录
     * @param relationId   关联对象id
     * @return true 存在
     */
    public boolean relationTargetExists(Integer relationType, Long relationId) {
        if (relationType == null || relationId == null) {
            return false;
        }
        if (HrTalkRelationTypeEnum.TASK.getVal().equals(relationType)) {
            Long count = coTaskManageMapper.selectCount(new LambdaQueryWrapper<CoTaskManage>()
                    .eq(CoTaskManage::getTaskId, relationId));
            return count != null && count > 0;
        }
        if (HrTalkRelationTypeEnum.PLAN.getVal().equals(relationType)) {
            Long count = coPlanManageMapper.selectCount(new LambdaQueryWrapper<CoPlanManage>()
                    .eq(CoPlanManage::getPlanId, relationId));
            return count != null && count > 0;
        }
        if (HrTalkRelationTypeEnum.CONFERENCE.getVal().equals(relationType)) {
            Long count = coConferenceMgtMapper.selectCount(new LambdaQueryWrapper<CoConferenceBaseInfo>()
                    .eq(CoConferenceBaseInfo::getId, relationId));
            return count != null && count > 0;
        }
        return false;
    }

    /**
     * 查询面谈关联对象 id 集合（relationType 为空时返回全部类型）
     *
     * @param talkId       面谈任务id
     * @param relationType 关联类型
     * @return 关联对象id集合
     */
    private List<Long> relationIds(Long talkId, Integer relationType) {
        return relationEntities(talkId, relationType).stream()
                .map(HrTalkRelation::getRelationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 查询面谈关联对象实体集合（relationType 为空时返回全部类型）
     *
     * @param talkId       面谈任务id
     * @param relationType 关联类型
     * @return 关联对象实体集合
     */
    private List<HrTalkRelation> relationEntities(Long talkId, Integer relationType) {
        LambdaQueryWrapper<HrTalkRelation> wrapper = new LambdaQueryWrapper<HrTalkRelation>()
                .eq(HrTalkRelation::getTalkId, talkId);
        if (relationType != null) {
            wrapper.eq(HrTalkRelation::getRelationType, relationType);
        }
        List<HrTalkRelation> relations = hrTalkRelationMapper.selectList(wrapper);
        return relations != null ? relations : Collections.emptyList();
    }

    /**
     * 按关联类型计数
     *
     * @param relations    关联对象集合
     * @param relationType 关联类型
     * @return 数量
     */
    private Long countByType(List<HrTalkRelation> relations, Integer relationType) {
        return relations.stream().filter(item -> relationType.equals(item.getRelationType())).count();
    }

    /**
     * 构造分页对象（页码/页大小缺省兜底，避免空指针）
     *
     * @param reqVo 查询入参
     * @return 分页对象
     */
    private <T> Page<T> buildPage(HrTalkRelationPageReqVo reqVo) {
        long pageNum = reqVo.getPageNum() != null && reqVo.getPageNum() > 0 ? reqVo.getPageNum() : 1L;
        long pageSize = reqVo.getPageSize() != null && reqVo.getPageSize() > 0 ? reqVo.getPageSize() : DEFAULT_PAGE_SIZE;
        return new Page<>(pageNum, pageSize);
    }
}
