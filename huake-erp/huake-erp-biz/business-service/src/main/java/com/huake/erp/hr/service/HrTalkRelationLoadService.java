package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.service.CoPlanParticipantsService;
import com.huake.erp.co.service.CoTaskParticipantService;
import com.huake.erp.hr.entity.HrTalkRelation;
import com.huake.erp.hr.enums.HrTalkRelationTypeEnum;
import com.huake.erp.hr.vo.resp.HrTalkRelationRespVo;
import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.dao.CoPlanManageMapper;
import com.huake.erp.co.dao.CoTaskManageMapper;
import com.huake.erp.model.base.enums.ParticipantTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 面谈关联对象组装 服务实现类（工作任务/工作计划/会议记录三表换算编码、标题与状态列，单向展示）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Slf4j
@Service
public class HrTalkRelationLoadService {

    @Resource
    private CoTaskManageMapper coTaskManageMapper;

    @Resource
    private CoPlanManageMapper coPlanManageMapper;

    @Resource
    private CoConferenceMgtMapper coConferenceMgtMapper;

    @Resource
    private CoTaskParticipantService coTaskParticipantService;

    @Resource
    private CoPlanParticipantsService coPlanParticipantsService;

    /**
     * 批量组装关联对象展示项（编码+标题+状态列+负责人，按类型分组一次查询，避免逐条访问）
     *
     * @param relations 关联对象实体集合
     * @param orgId     组织id（查询任务/计划负责人参与人用，为空时不换算负责人）
     * @return 展示项集合
     */
    public List<HrTalkRelationRespVo> buildRelationRespVos(List<HrTalkRelation> relations, Long orgId) {
        List<HrTalkRelationRespVo> respList = new ArrayList<>();
        if (CollUtil.isEmpty(relations)) {
            return respList;
        }
        // 1. 按类型分组
        Map<Integer, List<HrTalkRelation>> groupByType = relations.stream()
                .collect(Collectors.groupingBy(HrTalkRelation::getRelationType));
        List<HrTalkRelation> taskRels = groupByType.get(HrTalkRelationTypeEnum.TASK.getVal());
        List<HrTalkRelation> planRels = groupByType.get(HrTalkRelationTypeEnum.PLAN.getVal());
        List<HrTalkRelation> conferenceRels = groupByType.get(HrTalkRelationTypeEnum.CONFERENCE.getVal());
        // 2. 工作任务：task_code + title + state + priorityLevelId + 负责人（主键 task_id）
        if (CollUtil.isNotEmpty(taskRels)) {
            List<Long> ids = taskRels.stream().map(HrTalkRelation::getRelationId).collect(Collectors.toList());
            List<CoTaskManage> tasks = coTaskManageMapper.selectList(new LambdaQueryWrapper<CoTaskManage>()
                    .in(CoTaskManage::getTaskId, ids));
            Map<Long, CoTaskManage> taskMap = tasks.stream()
                    .collect(Collectors.toMap(CoTaskManage::getTaskId, t -> t, (a, b) -> a));
            Map<Long, String> taskMainNameMap = taskMainNames(ids, orgId);
            for (HrTalkRelation relation : taskRels) {
                CoTaskManage task = taskMap.get(relation.getRelationId());
                HrTalkRelationRespVo respVo = buildRespVo(relation, HrTalkRelationTypeEnum.TASK,
                        task != null ? task.getTaskCode() : null, task != null ? task.getTitle() : null);
                fillTaskState(respVo, task != null ? task.getState() : null,
                        task != null ? task.getPriorityLevelId() : null);
                respVo.setMainName(taskMainNameMap.get(relation.getRelationId()));
                respList.add(respVo);
            }
        }
        // 3. 工作计划：plan_code + title + state + priorityLevelId + 负责人（主键 plan_id）
        if (CollUtil.isNotEmpty(planRels)) {
            List<Long> ids = planRels.stream().map(HrTalkRelation::getRelationId).collect(Collectors.toList());
            List<CoPlanManage> plans = coPlanManageMapper.selectList(new LambdaQueryWrapper<CoPlanManage>()
                    .in(CoPlanManage::getPlanId, ids));
            Map<Long, CoPlanManage> planMap = plans.stream()
                    .collect(Collectors.toMap(CoPlanManage::getPlanId, p -> p, (a, b) -> a));
            Map<Long, String> planMainNameMap = planMainNames(ids, orgId);
            for (HrTalkRelation relation : planRels) {
                CoPlanManage plan = planMap.get(relation.getRelationId());
                HrTalkRelationRespVo respVo = buildRespVo(relation, HrTalkRelationTypeEnum.PLAN,
                        plan != null ? plan.getPlanCode() : null, plan != null ? plan.getTitle() : null);
                fillTaskState(respVo, plan != null ? plan.getState() : null,
                        plan != null ? plan.getPriorityLevelId() : null);
                respVo.setMainName(planMainNameMap.get(relation.getRelationId()));
                respList.add(respVo);
            }
        }
        // 4. 会议记录：code + conference_theme + status + conferenceTypeName
        if (CollUtil.isNotEmpty(conferenceRels)) {
            List<Long> ids = conferenceRels.stream().map(HrTalkRelation::getRelationId).collect(Collectors.toList());
            List<CoConferenceBaseInfo> conferences = coConferenceMgtMapper.selectList(
                    new LambdaQueryWrapper<CoConferenceBaseInfo>().in(CoConferenceBaseInfo::getId, ids));
            Map<Long, CoConferenceBaseInfo> conferenceMap = conferences.stream()
                    .collect(Collectors.toMap(CoConferenceBaseInfo::getId, c -> c, (a, b) -> a));
            for (HrTalkRelation relation : conferenceRels) {
                CoConferenceBaseInfo conference = conferenceMap.get(relation.getRelationId());
                HrTalkRelationRespVo respVo = buildRespVo(relation, HrTalkRelationTypeEnum.CONFERENCE,
                        conference != null ? conference.getCode() : null,
                        conference != null ? Objects.toString(conference.getConferenceTheme(), null) : null);
                fillConferenceState(respVo, conference != null ? conference.getStatus() : null,
                        conference != null ? conference.getConferenceTypeName() : null);
                respList.add(respVo);
            }
        }
        return respList;
    }

    /**
     * 回填任务/计划状态与优先级（关联项列表展示状态、优先级列）
     *
     * @param respVo          展示项
     * @param state           状态值
     * @param priorityLevelId 优先级id
     */
    private void fillTaskState(HrTalkRelationRespVo respVo, Integer state, Long priorityLevelId) {
        respVo.setRelationState(state);
        respVo.setPriorityLevelId(priorityLevelId);
    }

    /**
     * 回填会议状态与类型名称（关联会议列表展示会议状态、会议类型列）
     *
     * @param respVo             展示项
     * @param status             会议状态值
     * @param conferenceTypeName 会议类型名称
     */
    private void fillConferenceState(HrTalkRelationRespVo respVo, Integer status, String conferenceTypeName) {
        respVo.setRelationState(status);
        respVo.setConferenceTypeName(conferenceTypeName);
    }

    /**
     * 任务负责人姓名映射（主责参与人，orgId 为空时不做换算）
     *
     * @param taskIds 任务id集合
     * @param orgId   组织id
     * @return 任务id → 负责人姓名
     */
    private Map<Long, String> taskMainNames(List<Long> taskIds, Long orgId) {
        if (orgId == null || CollUtil.isEmpty(taskIds)) {
            return Map.of();
        }
        List<CoTaskParticipant> participants = coTaskParticipantService.selectListByTaskIds(
                taskIds, ParticipantTypeEnum.MAIN.getValue(), orgId);
        return CollUtil.emptyIfNull(participants).stream()
                .filter(item -> item.getTaskId() != null && item.getUserName() != null)
                .collect(Collectors.toMap(CoTaskParticipant::getTaskId, CoTaskParticipant::getUserName, (a, b) -> a));
    }

    /**
     * 计划负责人姓名映射（主责参与人，orgId 为空时不做换算）
     *
     * @param planIds 计划id集合
     * @param orgId   组织id
     * @return 计划id → 负责人姓名
     */
    private Map<Long, String> planMainNames(List<Long> planIds, Long orgId) {
        if (orgId == null || CollUtil.isEmpty(planIds)) {
            return Map.of();
        }
        List<CoPlanParticipants> participants = coPlanParticipantsService.selectListByPlanIds(
                planIds, ParticipantTypeEnum.MAIN.getValue(), orgId);
        return CollUtil.emptyIfNull(participants).stream()
                .filter(item -> item.getPlanId() != null && item.getUserName() != null)
                .collect(Collectors.toMap(CoPlanParticipants::getPlanId, CoPlanParticipants::getUserName, (a, b) -> a));
    }

    /**
     * 构建单条展示项
     */
    private HrTalkRelationRespVo buildRespVo(HrTalkRelation relation, HrTalkRelationTypeEnum typeEnum,
                                             String code, String title) {
        HrTalkRelationRespVo respVo = new HrTalkRelationRespVo();
        respVo.setRelationType(relation.getRelationType());
        respVo.setRelationTypeName(typeEnum.getDesc());
        respVo.setRelationId(relation.getRelationId());
        respVo.setRelationCode(code);
        respVo.setRelationTitle(title);
        return respVo;
    }
}
