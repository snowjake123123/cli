package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluatorObviousCommentMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObviousComment;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousCommentAddVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousCommentDelVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousCommentRespVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 绩效评估评估小结 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
public class PerfEvaluatorObviousCommentService extends ServiceImpl<PerfEvaluatorObviousCommentMapper, PerfEvaluatorObviousComment>
        implements IService<PerfEvaluatorObviousComment> {

    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;

    /**
     * 添加评估小结
     *
     * @param addVo 增加参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(PerfEvaluatorObviousCommentAddVo addVo) {
        PerfEvaluation evaluation = perfEvaluationService.getById(addVo.getEvaluationId());
        if (Objects.isNull(evaluation)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }

        // 校验是否可以添加评估小结
        if (!perfEvaluationCheckService.canOperatedCheck(addVo.getEvaluationId())) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_AUTH_NOT_ADD);
        }
        PerfEvaluatorObviousComment obviousComment = getPerfEvaluatorObviousComment(addVo, evaluation);
        save(obviousComment);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除评估小结
     *
     * @param delVo 删除的参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> removeByDelVo(PerfEvaluatorObviousCommentDelVo delVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        ErrorCodeModel errorCodeModel = checkDelData(delVo, user);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        LambdaUpdateWrapper<PerfEvaluatorObviousComment> lambdaUpdateWrapper = new LambdaUpdateWrapper<PerfEvaluatorObviousComment>()
                .set(PerfEvaluatorObviousComment::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .set(PerfEvaluatorObviousComment::getUpdateBy, user.getUserId())
                .set(PerfEvaluatorObviousComment::getUpdateTime, new Date())
                .in(PerfEvaluatorObviousComment::getObviousCommentId, delVo.getObviousCommentIdList());
        update(lambdaUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除数据校验
     *
     * @param delVo 删除的参数
     * @param user  用户信息
     * @return 错误信息
     */
    private ErrorCodeModel checkDelData(PerfEvaluatorObviousCommentDelVo delVo, SecurityUserInfo user) {
        // 校验考核信息是否存在
        PerfEvaluation evaluation = perfEvaluationService.getById(delVo.getEvaluationId());
        if (Objects.isNull(evaluation)) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS;
        }

        // 不能进行评估小结操作
        if (!perfEvaluationCheckService.canOperatedCheck(delVo.getEvaluationId())) {
            return HrErrorCode.HR_PERF_EVALUATION_AUTH_NOT_DEL;
        }

        List<PerfEvaluatorObviousComment> perfEvaluatorObviousComments = listByIds(delVo.getObviousCommentIdList());
        if (!Objects.equals(perfEvaluatorObviousComments.size(), delVo.getObviousCommentIdList().size())) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_EXIST;
        }

        if (perfEvaluatorObviousComments.stream().anyMatch(item -> !Objects.equals(item.getCreateBy(), user.getUserId()))) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_CREATED_BY_MYSELF;
        }
        return null;
    }

    /**
     * 获取绩效评估信息
     *
     * @param evaluationId 考核方案id
     * @return 评估小结集合
     */
    public List<PerfEvaluatorObviousCommentRespVo> selectByEvaluationId(Long evaluationId) {
        List<PerfEvaluatorObviousComment> evaluatorObviousCommentList = baseMapper.selectByEvaluationId(evaluationId);
        List<PerfEvaluatorObviousCommentRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(evaluatorObviousCommentList)) {
            return result;
        }

        List<Long> userIds = evaluatorObviousCommentList.stream()
                .map(PerfEvaluatorObviousComment::getCreateBy).distinct().toList();
        List<SysUserAvatarVo> sysUsers = sysAccountService.getAvatarByUserIds(userIds);
        Map<Long, String> userMap = sysUsers.stream()
                .filter(item -> StringUtils.isNotBlank(item.getAccountAvatarPath()))
                .collect(Collectors.toMap(SysUserAvatarVo::getUserId, SysUserAvatarVo::getAccountAvatarPath));

        for (PerfEvaluatorObviousComment perfEvaluatorObviousComment : evaluatorObviousCommentList) {
            PerfEvaluatorObviousCommentRespVo vo = new PerfEvaluatorObviousCommentRespVo();
            BeanUtils.copyProperties(perfEvaluatorObviousComment, vo);
            vo.setUserAvatarPath(userMap.get(perfEvaluatorObviousComment.getCreateBy()));
            result.add(vo);
        }
        return result;
    }

    /**
     * 根据评分人信息删除评分小结信息
     *
     * @param obviousIdList 评分人信息
     */
    public void deleteByObviousIdList(List<Long> obviousIdList) {
        if (CollUtil.isEmpty(obviousIdList)) {
            return;
        }

        LambdaQueryWrapper<PerfEvaluatorObviousComment> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorObviousComment>()
                .in(PerfEvaluatorObviousComment::getObviousId, obviousIdList);
        remove(queryWrapper);
    }

    /**
     * 组装评估小结信息
     *
     * @param addVo      增加评估小结信息
     * @param evaluation 评估信息
     * @return 评估小结信息
     */
    private static PerfEvaluatorObviousComment getPerfEvaluatorObviousComment(PerfEvaluatorObviousCommentAddVo addVo,
                                                                              PerfEvaluation evaluation) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PerfEvaluatorObviousComment obviousComment = new PerfEvaluatorObviousComment();
        obviousComment.setEvaluationId(evaluation.getEvaluationId());
        obviousComment.setObviousId(evaluation.getObviousId());
        obviousComment.setCommentContent(addVo.getCommentContent());
        obviousComment.setCreateBy(user.getUserId());
        obviousComment.setCreateName(user.getRealName());
        obviousComment.setCreateTime(new Date());
        obviousComment.setUpdateBy(user.getUserId());
        obviousComment.setUpdateTime(new Date());
        obviousComment.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        return obviousComment;
    }
}
