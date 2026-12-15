package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfIndicatorInfoMgtMapper;
import com.huake.erp.hr.entity.perf.PerfIndicatorInfoManagement;
import com.huake.erp.hr.enums.PerfIndicatorInfoTypeEnum;
import com.huake.erp.hr.vo.req.PerfIndicatorInfoManagementVo;
import com.huake.erp.hr.vo.req.PerfIndicatorInfoReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorInfoRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 指标信息管理服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Slf4j
@Service
public class PerfIndicatorInfoMgtService extends ServiceImpl<PerfIndicatorInfoMgtMapper, PerfIndicatorInfoManagement> {
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 分页查询信息管理列表
     *
     * @param reqVo 查询条件
     * @return 信息管理列表
     */
    public BaseResult<Page<PerfIndicatorInfoRespVo>> pageList(PerfIndicatorInfoReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<PerfIndicatorInfoRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (PerfIndicatorInfoTypeEnum.WEIGHT.getVal().equals(reqVo.getType())) {
            // 查询权重
            page = baseMapper.findAllByWeight(page, reqVo, user.getOrgId());
        } else {
            // 查询来源、标签数据
            page = baseMapper.findAllByOther(page, reqVo, user.getOrgId());
        }
        if (CollUtil.isNotEmpty(page.getRecords())) {
            String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, UserLocaleContextHolder.getLocale());
            page.getRecords().forEach(item -> {
                if (Objects.equals(item.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    item.setCreateName(systemCreator);
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<List<PerfIndicatorInfoRespVo>> allList(PerfIndicatorInfoReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<PerfIndicatorInfoRespVo> result;
        if (PerfIndicatorInfoTypeEnum.WEIGHT.getVal().equals(reqVo.getType())) {
            // 查询权重
            result = baseMapper.findAllByWeight(reqVo, user.getOrgId());
        } else {
            // 查询来源、标签数据
            result = baseMapper.findAllByOther(reqVo, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增
     *
     * @param addVo 信息对象
     * @return 添加的新对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PerfIndicatorInfoManagement> add(PerfIndicatorInfoManagementVo addVo) {
        // 判重
        if (PerfIndicatorInfoTypeEnum.WEIGHT.getVal().equals(addVo.getType())) {
            // 校验数据合法性
            checkInteger(addVo.getDescription());
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 用户自定义判重
        judgmentUserDefined(addVo, user, false, null);

        PerfIndicatorInfoManagement indicatorInfo = new PerfIndicatorInfoManagement();
        BeanUtils.copyProperties(addVo, indicatorInfo);
        indicatorInfo.setOrgId(user.getOrgId());
        indicatorInfo.setCreateName(user.getRealName());

        save(indicatorInfo);
        return BaseResult.ofSuccess(indicatorInfo);
    }

    private void checkInteger(String description) {
        try {
            int value = Integer.parseInt(description);
            if (value <= 0 || value > 100) {
                throw new ServiceException(HrErrorCode.E72442);
            }
        } catch (NumberFormatException e) {
            throw new ServiceException(HrErrorCode.E72443);
        }
    }

    private void judgmentUserDefined(PerfIndicatorInfoManagementVo infoVo,
                                     SecurityUserInfo user,
                                     boolean isUpdate, Long id) {
        LambdaQueryWrapper<PerfIndicatorInfoManagement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PerfIndicatorInfoManagement::getDescription, infoVo.getDescription());
        wrapper.eq(PerfIndicatorInfoManagement::getType, infoVo.getType());
        wrapper.eq(PerfIndicatorInfoManagement::getOrgId, user.getOrgId());
        if (isUpdate) {
            wrapper.ne(PerfIndicatorInfoManagement::getId, id);
        }
        long repeatCount = count(wrapper);
        if (repeatCount > 0) {
            throw new ServiceException(HrErrorCode.HR_DATA_ALREADY_EXISTS);
        }
    }

    /**
     * 删除
     *
     * @param ids 数据id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        int isSuccess = baseMapper.deleteByIds(ids);
        if (isSuccess <= 0) {
            return BaseResult.ofFail(HrErrorCode.HR_FAIL_TO_DELETE);
        }

        return BaseResult.ofSuccess(isSuccess);
    }

    /**
     * 修改
     *
     * @param updateVo 信息对象
     * @return 修改后的新对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PerfIndicatorInfoManagement> edit(Long id, PerfIndicatorInfoManagementVo updateVo) {
        PerfIndicatorInfoManagement indicatorInfo = getById(id);
        if (Objects.isNull(indicatorInfo)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 判重
        if (PerfIndicatorInfoTypeEnum.WEIGHT.getVal().equals(updateVo.getType())) {
            // 校验数据合法性
            checkInteger(updateVo.getDescription());
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 用户自定义判重
        judgmentUserDefined(updateVo, user, true, id);

        BeanUtils.copyProperties(updateVo, indicatorInfo);
        if (CommonConstants.SYSTEM_BY.equals(indicatorInfo.getCreateBy())) {
            indicatorInfo.setCreateBy(user.getUserId());
            indicatorInfo.setCreateName(user.getRealName());
        }
        updateById(indicatorInfo);
        return BaseResult.ofSuccess(indicatorInfo);
    }

    /**
     * 启用
     *
     * @param ids 数据id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> enable(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 用户自定义数据启用
        if (CollUtil.isNotEmpty(ids)) {
            editStatusByIdAndOrgId(ids, user, Boolean.TRUE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 禁用
     *
     * @param ids 数据id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> disabled(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 用户自定义数据启用
        if (CollUtil.isNotEmpty(ids)) {
            editStatusByIdAndOrgId(ids, user, Boolean.FALSE);
        }
        return BaseResult.ofSuccess();
    }

    private void editStatusByIdAndOrgId(List<Long> ids, SecurityUserInfo user, Boolean status) {
        update(new LambdaUpdateWrapper<PerfIndicatorInfoManagement>()
                .set(PerfIndicatorInfoManagement::getStatus, status)
                .set(PerfIndicatorInfoManagement::getUpdateBy, user.getUserId())
                .set(PerfIndicatorInfoManagement::getUpdateTime, new Date())
                .in(PerfIndicatorInfoManagement::getId, ids)
                .eq(PerfIndicatorInfoManagement::getOrgId, user.getOrgId()));
    }
}
