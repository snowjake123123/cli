package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluatorObviousMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRespVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.user.service.SysUserCommonService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 绩效评估人分数表 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
public class PerfEvaluatorObviousService extends ServiceImpl<PerfEvaluatorObviousMapper, PerfEvaluatorObvious>
        implements IService<PerfEvaluatorObvious> {

    @Resource
    private PerfEvaluatorObviousCommentService perfEvaluatorObviousCommentService;
    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private PerfEvaluatorObviousScoreService perfEvaluatorObviousScoreService;
    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 更新分数
     *
     * @param obviousId   评分人id
     * @param score       分数
     */
    public void updateScore(Long obviousId, BigDecimal score) {
        LambdaUpdateWrapper<PerfEvaluatorObvious> queryWrapper = new LambdaUpdateWrapper<PerfEvaluatorObvious>()
                .eq(PerfEvaluatorObvious::getObviousId, obviousId)
                .set(PerfEvaluatorObvious::getScore, score)
                .set(PerfEvaluatorObvious::getUpdateTime, new Date())
                .set(PerfEvaluatorObvious::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId());
        update(queryWrapper);
    }

    /**
     * 根据考核方案获取绩效评估人分数
     *
     * @param evaluationId 考核方案id
     * @return 绩效评估人分数
     */
    public List<PerfEvaluatorObvious> getEvaluatorObviousByEvaluationId(Long evaluationId) {
        LambdaQueryWrapper<PerfEvaluatorObvious> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObvious>()
                .eq(PerfEvaluatorObvious::getEvaluationId, evaluationId);
        return setAppraiserName(list(queryWrapper));
    }

    /**
     * 根据考核方案获取绩效评估人分数
     *
     * @param evaluationIds 考核方案id
     * @return 绩效评估人分数
     */
    public List<PerfEvaluatorObvious> getEvaluatorObviousByEvaluationIds(List<Long> evaluationIds) {
        if (CollUtil.isEmpty(evaluationIds)) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<PerfEvaluatorObvious> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObvious>()
                .in(PerfEvaluatorObvious::getEvaluationId, evaluationIds);
        return setAppraiserName(list(queryWrapper));
    }

    /**
     * 获取绩效评估人分数
     *
     * @param evaluationId 考核方案id
     * @return 绩效评估人分数
     */
    public List<PerfEvaluatorObviousRespVo> selectByEvaluationId(Long evaluationId) {
        List<PerfEvaluatorObvious> obviousList = getEvaluatorObviousByEvaluationId(evaluationId);
        return BeanUtil.copyToList(obviousList, PerfEvaluatorObviousRespVo.class);
    }

    /**
     * 获取绩效评估人分数
     *
     * @param evaluationIds 考核方案id
     * @return 绩效评估人分数
     */
    public Map<Long, List<PerfEvaluatorObviousRespVo>> selectMapByEvaluationIds(List<Long> evaluationIds) {
        if (CollUtil.isEmpty(evaluationIds)) {
            return new HashMap<>();
        }
        List<PerfEvaluatorObvious> obviousList = getEvaluatorObviousByEvaluationIds(evaluationIds);
        List<PerfEvaluatorObviousRespVo> obviousRespVos = BeanUtil.copyToList(obviousList, PerfEvaluatorObviousRespVo.class);
        return obviousRespVos.stream().collect(Collectors.groupingBy(PerfEvaluatorObviousRespVo::getEvaluationId));
    }

    /**
     * 根据id更新逾期状态以及时间
     *
     * @param obviousId        主键id
     * @param evaluationStatus 状态值
     */
    public void updateEvaluationStatusById(Long obviousId, Integer evaluationStatus) {
        LambdaUpdateWrapper<PerfEvaluatorObvious> queryWrapper = new LambdaUpdateWrapper<PerfEvaluatorObvious>()
                .eq(PerfEvaluatorObvious::getObviousId, obviousId)
                .set(PerfEvaluatorObvious::getEvaluationStatus, evaluationStatus)
                .set(PerfEvaluatorObvious::getRatingDate, new Date());
        update(queryWrapper);
    }

    /**
     * 清空评分人的信息  打分信息、
     * 删除 增减分项、评估小结等
     * 逾期造成的数据
     *
     * @param obviousIdList 评分人的信息
     */
    public void deleteCurrentReviewerData(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }
        // 打分信息删除
        perfEvaluatorObviousRuleService.updateDefaultScore(obviousIdList);
        // 增减分项删除
        perfEvaluatorObviousScoreService.deleteByObviousIdList(obviousIdList);
        // 评估小结删除
        perfEvaluatorObviousCommentService.deleteByObviousIdList(obviousIdList);
    }

    /**
     * 删除评分人数据
     * 转交造成的数据删除
     *
     * @param obviousIdList 评分人信息
     */
    public void deleteTransferInfo(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }
        LambdaUpdateWrapper<PerfEvaluatorObvious> lambdaUpdateWrapper = new LambdaUpdateWrapper<PerfEvaluatorObvious>()
                .in(PerfEvaluatorObvious::getObviousId, obviousIdList)
                .set(PerfEvaluatorObvious::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .set(PerfEvaluatorObvious::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(PerfEvaluatorObvious::getUpdateTime, new Date());
        update(lambdaUpdateWrapper);
        // 删除打分信息
        perfEvaluatorObviousRuleService.deleteByObviousIdList(obviousIdList);
        // 增减分项删除
        perfEvaluatorObviousScoreService.deleteByObviousIdList(obviousIdList);
        // 评估小结删除
        perfEvaluatorObviousCommentService.deleteByObviousIdList(obviousIdList);
    }

    /**
     * 设置考核人名称
     *
     * @param list 考核人信息
     * @return 考核人信息
     */
    private List<PerfEvaluatorObvious> setAppraiserName(List<PerfEvaluatorObvious> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        sysUserCommonService.setUserName(list, PerfEvaluatorObvious::getAppraiserId, PerfEvaluatorObvious::setAppraiserName);
        return list;
    }
}
