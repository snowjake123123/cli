package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluationFunnelMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.vo.req.EvaluationFunnelReqVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 漏斗服务类
 *
 * @author heyangyang
 * @since 2024-08-25
 */
@Service
public class PerfEvaluationFunnelService {

    @Resource
    private PerfEvaluationFunnelMapper perfEvaluationFunnelMapper;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取漏斗数据
     *
     * @param paramVo 参数
     * @return 漏斗数据
     */
    public List<Integer> getEvaluationStatus(EvaluationFunnelReqVo paramVo) {
        return getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfEvaluation::getEvaluationStatus))
                .stream().map(Integer::parseInt).collect(Collectors.toList());
    }

    /**
     * 获取部门名称
     *
     * @param paramVo 参数
     * @return 部门名称
     */
    public List<String> getDeptName(EvaluationFunnelReqVo paramVo) {
        return getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfEvaluation::getDeptName));
    }

    /**
     * 获取岗位名称
     *
     * @param paramVo 参数
     * @return 岗位名称
     */
    public List<String> getPostName(EvaluationFunnelReqVo paramVo) {
        List<String> strings = getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfEvaluation::getPostName));
        if (CollUtil.isNotEmpty(strings)) {
            strings.removeIf(NullDefaultConstants.NULL_STR::equals);
            strings.add(0, i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
        }
        return strings;
    }

    /**
     * 获取被考核人名称
     *
     * @param paramVo 参数
     * @return 评估人名称
     */
    public List<SysUser> getAssessor(EvaluationFunnelReqVo paramVo) {
        List<Long> userIds = getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfEvaluation::getAssessorId))
                .stream().map(Long::parseLong).toList();
        return sysUserQueryService.getUserByIds(userIds);
    }

    /**
     * 评估人名称
     *
     * @param paramVo 参数
     * @return 评估人名称
     */
    public List<SysUser> getAppraiser(EvaluationFunnelReqVo paramVo) {
        List<Long> userIds = getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfEvaluation::getAppraiserId))
                .stream()
                .map(str -> NullDefaultConstants.NULL_STR.equals(str) ? NumberConstants.LONG_ZERO.toString() : str)
                .map(Long::parseLong)
                .toList();
        List<SysUser> userList = sysUserQueryService.getUserByIds(userIds);
        if (userIds.contains(NumberConstants.LONG_ZERO)) {
            SysUser user = new SysUser();
            user.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
            user.setUserId(NumberConstants.LONG_ZERO);
            userList.add(0, user);
        }
        return userList;
    }

    /**
     * 考核周期
     *
     * @param paramVo 参数
     * @return 考核周期
     */
    public List<String> getCycleType(EvaluationFunnelReqVo paramVo) {
        return getBaseSelect(paramVo, ColumnUtil.getFieldNameToUnderlineCase(PerfSchemeBase::getCycleType));
    }

    /**
     * 基础查询
     *
     * @param paramVo   参数
     * @param fieldName 字段名
     * @return 查询结果
     */
    private List<String> getBaseSelect(EvaluationFunnelReqVo paramVo, String fieldName) {
        setParam(paramVo, fieldName);
        List<String> result;
        if (paramVo.getType() == NumberConstants.ONE) {
            // 我的
            result = perfEvaluationFunnelMapper.getMyEvaluation(paramVo);
        } else if (paramVo.getType() == NumberConstants.TWO) {
            // 待我评分的
            result = perfEvaluationFunnelMapper.getToBeEvaluation(paramVo);
        } else {
            result = perfEvaluationFunnelMapper.getEvaluation(paramVo);
        }
        return result;
    }

    /**
     * 参数设置
     *
     * @param paramVo   参数
     * @param fieldName 字段名
     */
    private void setParam(EvaluationFunnelReqVo paramVo, String fieldName) {
        if (Objects.nonNull(paramVo.getEndDate())) {
            paramVo.setEndDate(DateUtil.endOfDay(paramVo.getEndDate()));
        }
        paramVo.setUserId(SecurityUtil.getUser().getUserId());
        paramVo.setColumnName(fieldName);
    }
}
