package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluatorObviousScoreMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObviousScore;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousScoreReqVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreRespVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserCommonService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 绩效评估增减分表 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
public class PerfEvaluatorObviousScoreService extends ServiceImpl<PerfEvaluatorObviousScoreMapper, PerfEvaluatorObviousScore>
        implements IService<PerfEvaluatorObviousScore> {
    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 获取已评过分的增减分项
     *
     * @param evaluationIdList 方案信息
     * @return 已评过分的增减分项
     */
    public Map<Long, Long> getCompletedScore(List<Long> evaluationIdList) {
        List<PerfEvaluatorObviousScoreRespVo> scoreRespVoList = baseMapper.countCompletedScore(evaluationIdList);
        return scoreRespVoList.stream().collect(Collectors.groupingBy(PerfEvaluatorObviousScoreRespVo::getEvaluationId, Collectors.counting()));
    }

    /**
     * 根据方案id获取已评过分的增减分项
     *
     * @param evaluationId 绩效方案id
     * @return 已评过分的增减分项
     */
    public List<PerfEvaluatorObviousScoreDetailRespVo> selectByEvaluationId(Long evaluationId) {
        return baseMapper.selectByEvaluationId(evaluationId);
    }

    public Map<Long, List<PerfEvaluatorObviousScoreDetailRespVo>> selectMapByEvaluationIds(List<Long> evaluationIds) {
        if (CollUtil.isEmpty(evaluationIds)) {
            return new HashMap<>();
        }
        List<PerfEvaluatorObviousScoreDetailRespVo> detailRespVos = baseMapper.selectByEvaluationIds(evaluationIds);
        return setAppraiserName(detailRespVos).stream().collect(Collectors.groupingBy(PerfEvaluatorObviousScoreDetailRespVo::getEvaluationId));
    }

    /**
     * 设置考核人名称
     *
     * @param list 考核人信息
     * @return 考核人信息
     */
    private List<PerfEvaluatorObviousScoreDetailRespVo> setAppraiserName(List<PerfEvaluatorObviousScoreDetailRespVo> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        sysUserCommonService.setUserName(list, PerfEvaluatorObviousScoreDetailRespVo::getAppraiserId,
                PerfEvaluatorObviousScoreDetailRespVo::setAppraiserName);
        return list;
    }

    /**
     * 更新批量评分
     *
     * @param obviousId                 评分人id
     * @param evaluatorObviousscoreList 评分列表
     */
    public void upsert(Long obviousId, List<PerfEvaluatorObviousScoreReqVo> evaluatorObviousscoreList) {
        LambdaQueryWrapper<PerfEvaluatorObviousScore> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObviousScore>()
                .eq(PerfEvaluatorObviousScore::getObviousId, obviousId);
        List<PerfEvaluatorObviousScore> list = list(queryWrapper);
        List<Long> dbObviousIdList = list.stream().map(PerfEvaluatorObviousScore::getObviousScoreId).toList();

        SecurityUserInfo user = SecurityUtil.getUser();
        // 批量修改原有数据
        List<PerfEvaluatorObviousScoreReqVo> updateBatch = evaluatorObviousscoreList.stream()
                .filter(item -> dbObviousIdList.contains(item.getObviousScoreId())).toList();
        if (CollUtil.isNotEmpty(updateBatch)) {
            List<PerfEvaluatorObviousScore> updateList = Lists.newArrayList();
            updateBatch.forEach(item -> {
                PerfEvaluatorObviousScore perfEvaluatorObviousScore = getScore(user, item);
                perfEvaluatorObviousScore.setObviousScoreId(item.getObviousScoreId());
                updateList.add(perfEvaluatorObviousScore);
            });
            updateBatchById(updateList);
        }

        // 批量新增数据
        List<PerfEvaluatorObviousScoreReqVo> insertBatch = evaluatorObviousscoreList.stream()
                .filter(item -> Objects.isNull(item.getObviousScoreId()))
                .toList();
        if (CollUtil.isNotEmpty(insertBatch)) {
            List<PerfEvaluatorObviousScore> insertList = Lists.newArrayList();
            insertBatch.forEach(item -> {
                PerfEvaluatorObviousScore perfEvaluatorObviousScore = getScore(user, item);
                perfEvaluatorObviousScore.setCreateBy(user.getUserId());
                perfEvaluatorObviousScore.setCreateTime(new Date());
                perfEvaluatorObviousScore.setCreateName(user.getRealName());
                perfEvaluatorObviousScore.setUpdateBy(user.getUserId());
                perfEvaluatorObviousScore.setUpdateTime(new Date());
                perfEvaluatorObviousScore.setObviousId(obviousId);
                perfEvaluatorObviousScore.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                insertList.add(perfEvaluatorObviousScore);
            });
            baseMapper.insertBatchSomeColumn(insertList);
        }

        // 删除已删除的
        List<Long> updObviousScoreIds = updateBatch.stream().map(PerfEvaluatorObviousScoreReqVo::getObviousScoreId).toList();
        List<Long> deleteIdList = list.stream()
                .map(PerfEvaluatorObviousScore::getObviousScoreId)
                .filter(obviousScoreId -> !updObviousScoreIds.contains(obviousScoreId))
                .distinct().toList();
        if (CollUtil.isNotEmpty(deleteIdList)) {
            LambdaUpdateWrapper<PerfEvaluatorObviousScore> updateWrapper = new LambdaUpdateWrapper<PerfEvaluatorObviousScore>()
                    .set(PerfEvaluatorObviousScore::getUpdateBy, user.getUserId())
                    .set(PerfEvaluatorObviousScore::getUpdateTime, new Date())
                    .set(PerfEvaluatorObviousScore::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                    .in(PerfEvaluatorObviousScore::getObviousScoreId, deleteIdList);
            update(updateWrapper);
        }
    }

    /**
     * 通用数据封装
     *
     * @param user 用户信息
     * @param item 数据评分信息
     * @return 评分信息
     */
    private PerfEvaluatorObviousScore getScore(SecurityUserInfo user, PerfEvaluatorObviousScoreReqVo item) {
        PerfEvaluatorObviousScore perfEvaluatorObviousScore = new PerfEvaluatorObviousScore();
        perfEvaluatorObviousScore.setScoreType(item.getScoreType());
        perfEvaluatorObviousScore.setArgument(item.getArgument());
        perfEvaluatorObviousScore.setScore(item.getScore());
        perfEvaluatorObviousScore.setUpdateBy(user.getUserId());
        perfEvaluatorObviousScore.setUpdateTime(new Date());
        return perfEvaluatorObviousScore;
    }

    /**
     * 根据评分人删除
     *
     * @param obviousIdList
     */
    public void deleteByObviousIdList(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }

        LambdaQueryWrapper<PerfEvaluatorObviousScore> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObviousScore>()
                .in(PerfEvaluatorObviousScore::getObviousId, obviousIdList);
        remove(queryWrapper);

    }


}
