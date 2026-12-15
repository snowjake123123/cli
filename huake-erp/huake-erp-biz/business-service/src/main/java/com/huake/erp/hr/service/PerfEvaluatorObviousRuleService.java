package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluatorObviousRuleMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.entity.scheme.PerfSchemeEvaluativeCriteria;
import com.huake.erp.hr.enums.PerfEvaluatorObviousLevelEnum;
import com.huake.erp.hr.service.scheme.PerfSchemeContentService;
import com.huake.erp.hr.service.scheme.PerfSchemeEvaluativeCriteriaService;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousRuleReqVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRuleDetailHierarchyRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRuleDetailRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 绩效评估分数细则表 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
public class PerfEvaluatorObviousRuleService extends ServiceImpl<PerfEvaluatorObviousRuleMapper, PerfEvaluatorObviousRule> {

    @Resource
    private PerfSchemeEvaluativeCriteriaService schemeEvaluativeCriteriaService;
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfSchemeContentService perfSchemeContentService;

    /**
     * 根据考核id查询考核详情
     *
     * @param evaluationId 考核方案id集合
     */
    public List<PerfEvaluatorObviousRuleDetailRespVo> selectByEvaluationId(Long evaluationId) {
        // 查询所有的数据
        List<PerfEvaluatorObviousRuleDetailRespVo> detailRespVoList = baseMapper.selectByEvaluationId(evaluationId);
        // 查询评估细则
        List<Long> schemeIds = detailRespVoList.stream().map(PerfEvaluatorObviousRuleDetailRespVo::getSchemeId).collect(Collectors.toList());
        // 获取评估方案信息
        if (CollUtil.isEmpty(schemeIds)) {
            return handlerNoScheme(evaluationId);
        }
        List<PerfSchemeEvaluativeCriteria> schemeEvaluativeCriteria =
                schemeEvaluativeCriteriaService.list(new LambdaQueryWrapper<PerfSchemeEvaluativeCriteria>()
                        .in(PerfSchemeEvaluativeCriteria::getSchemeId, schemeIds));
        Map<Long, List<PerfSchemeEvaluativeCriteria>> schemeEvaluativeCriteriaMap =
                schemeEvaluativeCriteria.stream()
                        .collect(Collectors.groupingBy(PerfSchemeEvaluativeCriteria::getContentId));
        detailRespVoList.forEach(i -> {
            if (CollUtil.isNotEmpty(schemeEvaluativeCriteriaMap.get(i.getContentId()))) {
                i.setEvaluativeCriteria(schemeEvaluativeCriteriaMap.get(i.getContentId()));
            }
        });
        Integer firstLevel = detailRespVoList.stream().map(PerfEvaluatorObviousRuleDetailRespVo::getLevel).min(Integer::compareTo).stream().findFirst().get();
        // 获取第一个节点
        List<PerfEvaluatorObviousRuleDetailRespVo> firstRule = detailRespVoList.stream()
                .filter(item -> Objects.equals(item.getLevel(), firstLevel))
                .toList();

        // 其他节点数据
        Map<Long, List<PerfEvaluatorObviousRuleDetailRespVo>> otherRuleMap = detailRespVoList.stream()
                .filter(item -> !Objects.equals(item.getLevel(), firstLevel))
                .collect(Collectors.groupingBy(PerfEvaluatorObviousRuleDetailRespVo::getSchemeContentId));

        // 遍历一级节点 填充后续的数据
        for (PerfEvaluatorObviousRuleDetailRespVo respVo : firstRule) {
            List<PerfEvaluatorObviousRuleDetailRespVo> perfEvaluatorObviousRuleDetailRespVos =
                    otherRuleMap.getOrDefault(respVo.getSchemeContentId(), Lists.newArrayList());

            // 填充后续评分的数据
            PerfEvaluatorObviousRuleDetailHierarchyRespVo hierarchyRespVo = BeanUtil.copyProperties(respVo, PerfEvaluatorObviousRuleDetailHierarchyRespVo.class);
            // 如果是自评 任一节点都可看自评分数
            if (PerfEvaluatorObviousLevelEnum.OBVIOUS.getVal().equals(hierarchyRespVo.getLevel())) {
                hierarchyRespVo.setShowScore(true);
            }
            List<PerfEvaluatorObviousRuleDetailHierarchyRespVo> hierarchyRespList = Lists.newArrayList(hierarchyRespVo);
            hierarchyRespList.addAll(getHierarchyRespVos(perfEvaluatorObviousRuleDetailRespVos, respVo));
            respVo.setHierarchyRespList(hierarchyRespList);
        }
        return firstRule;
    }

    /**
     * 更新评分规则
     *
     * @param evaluatorObviousRuleList 评分规则列表
     */
    public void updateBatch(List<PerfEvaluatorObviousRuleReqVo> evaluatorObviousRuleList) {
        List<PerfEvaluatorObviousRule> updateBatch = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (PerfEvaluatorObviousRuleReqVo ruleReqVo : evaluatorObviousRuleList) {
            // 保存评分规则
            PerfEvaluatorObviousRule rule = new PerfEvaluatorObviousRule();
            rule.setObviousRuleId(ruleReqVo.getObviousRuleId());
            rule.setMark(ruleReqVo.getMark());
            rule.setScore(ruleReqVo.getScore());
            rule.setCompleteDescription(ruleReqVo.getCompleteDescription());
            rule.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            rule.setUpdateBy(user.getUserId());
            rule.setUpdateTime(new Date());
            updateBatch.add(rule);
        }
        updateBatchById(updateBatch);
    }

    /**
     * 根据评分人获取评分规则
     *
     * @param obviousId 评分规则ID
     * @return 评分规则
     */
    public List<PerfEvaluatorObviousRule> selectByObviousId(Long obviousId) {
        LambdaQueryWrapper<PerfEvaluatorObviousRule> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObviousRule>()
                .eq(PerfEvaluatorObviousRule::getObviousId, obviousId);
        return list(queryWrapper);
    }

    /**
     * 获取层级数据
     *
     * @param perfEvaluatorObviousRuleDetailRespVos 层级数据
     * @param respVo                                首个评分规则id (后面需要替换新的 保存/提交的时候使用)
     * @return 层级数据
     */
    private static List<PerfEvaluatorObviousRuleDetailHierarchyRespVo> getHierarchyRespVos(
            List<PerfEvaluatorObviousRuleDetailRespVo> perfEvaluatorObviousRuleDetailRespVos,
            PerfEvaluatorObviousRuleDetailRespVo respVo) {
        List<PerfEvaluatorObviousRuleDetailHierarchyRespVo> hierarchyRespList = Lists.newArrayList();
        for (PerfEvaluatorObviousRuleDetailRespVo detailRespVo : perfEvaluatorObviousRuleDetailRespVos) {
            PerfEvaluatorObviousRuleDetailHierarchyRespVo vo = new PerfEvaluatorObviousRuleDetailHierarchyRespVo();
            vo.setAppraiserId(detailRespVo.getAppraiserId());
            vo.setMark(detailRespVo.getMark());
            vo.setLevel(detailRespVo.getLevel());
            vo.setObviousId(detailRespVo.getObviousId());
            respVo.setObviousRuleId(detailRespVo.getObviousRuleId());
            respVo.setSchemeContentId(detailRespVo.getSchemeContentId());
            hierarchyRespList.add(vo);
        }
        return hierarchyRespList;
    }

    /**
     * 没有评分人时获取详情
     *
     * @param evaluationId 评估id
     * @return 详情
     */
    private List<PerfEvaluatorObviousRuleDetailRespVo> handlerNoScheme(Long evaluationId) {
        PerfEvaluation evaluation = perfEvaluationService.getById(evaluationId);
        List<PerfSchemeEvaluativeCriteria> schemeEvaluativeCriteria =
                schemeEvaluativeCriteriaService.list(new LambdaQueryWrapper<PerfSchemeEvaluativeCriteria>()
                        .eq(PerfSchemeEvaluativeCriteria::getSchemeId, evaluation.getSchemeId()));

        List<PerfSchemeContent> perfSchemeContents = perfSchemeContentService.listBySchemeIds(Collections.singletonList(evaluation.getSchemeId()));

        List<PerfEvaluatorObviousRuleDetailRespVo> result = Lists.newArrayList();
        for (PerfSchemeContent perfSchemeContent : perfSchemeContents) {
            PerfEvaluatorObviousRuleDetailRespVo respVo = new PerfEvaluatorObviousRuleDetailRespVo();
            BeanUtil.copyProperties(perfSchemeContent, respVo);
            respVo.setObviousId(NumberConstants.LONG_ZERO);
            respVo.setLevel(PerfEvaluatorObviousLevelEnum.FIRST_LEVEL.getVal());
            respVo.setEvaluativeCriteria(schemeEvaluativeCriteria);
            PerfEvaluatorObviousRuleDetailHierarchyRespVo hierarchyRespVo = BeanUtil.copyProperties(respVo, PerfEvaluatorObviousRuleDetailHierarchyRespVo.class);
            respVo.setHierarchyRespList(Lists.newArrayList(hierarchyRespVo));
            result.add(respVo);
        }
        return result;
    }

    /**
     * 更新打分情况为默认打分
     *
     * @param obviousIdList 评分人信息
     */
    public void updateDefaultScore(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }

        LambdaUpdateWrapper<PerfEvaluatorObviousRule> updateWrapper = new LambdaUpdateWrapper<PerfEvaluatorObviousRule>()
                .set(PerfEvaluatorObviousRule::getMark, null)
                .set(PerfEvaluatorObviousRule::getScore, null)
                .in(PerfEvaluatorObviousRule::getObviousId, obviousIdList);
        update(updateWrapper);
    }

    /**
     * 删除打分信息
     *
     * @param obviousIdList 评分人信息
     */
    public void deleteByObviousIdList(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }

        LambdaQueryWrapper<PerfEvaluatorObviousRule> updateWrapper = new LambdaQueryWrapper<PerfEvaluatorObviousRule>()
                .in(PerfEvaluatorObviousRule::getObviousId, obviousIdList);
        remove(updateWrapper);

    }
}
