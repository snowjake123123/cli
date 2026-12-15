package com.huake.erp.hr.service.interview;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.RecruitLabelManageMapper;
import com.huake.erp.hr.entity.interview.RecruitLabelManage;
import com.huake.erp.hr.entity.interview.RecruitInterviewLabelRelation;
import com.huake.erp.hr.vo.req.interview.RecruitLabelManageReqVo;
import com.huake.erp.hr.vo.req.interview.RecruitLabelManageVo;
import com.huake.erp.hr.vo.resp.interview.RecruitLabelManagePageVo;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Slf4j
@Service
public class RecruitLabelManageService extends ServiceImpl<RecruitLabelManageMapper, RecruitLabelManage> {

    @Resource
    private RecruitInterviewLabelRelationService labelRelationService;

    public List<RecruitLabelManage> listByInterviewId(Long id) {
        return baseMapper.listByInterviewId(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(RecruitLabelManageVo labelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验重复
        List<RecruitLabelManage> descriptions = list(new LambdaQueryWrapper<RecruitLabelManage>()
                .eq(RecruitLabelManage::getDescription, labelVo.getDescription())
                .eq(RecruitLabelManage::getType, labelVo.getType()));
        if (CollUtil.isNotEmpty(descriptions)) {
            return BaseResult.ofFail(HrErrorCode.THE_TAG_ALREADY_EXISTS);
        }

        RecruitLabelManage label = new RecruitLabelManage();
        BeanUtils.copyProperties(labelVo, label);
        label.setCreateName(user.getRealName());
        label.setOrgId(user.getOrgId());
        boolean save = save(label);
        if (save) {
            return BaseResult.ofSuccess();
        }
        log.error(">>> 面试管理标签保存失败，参数：{}", labelVo);
        return BaseResult.ofFail(BusinessCenterErrorCode.SAVE_FAILED);
    }

    public BaseResult<Page<RecruitLabelManagePageVo>> findList(RecruitLabelManageReqVo reqVo) {
        Page<RecruitLabelManagePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<RecruitLabelManagePageVo> iPage = baseMapper.findList(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        boolean del = removeBatchByIds(ids);
        if (del) {
            // 删除被禁用的标签引用
            labelRelationService.remove(new LambdaQueryWrapper<RecruitInterviewLabelRelation>()
                    .in(RecruitInterviewLabelRelation::getLabelId, ids));
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(CommonErrorCode.DELETION_FAILED);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, RecruitLabelManageVo labelVo) {
        RecruitLabelManage label = getById(id);
        if (Objects.isNull(label)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 校验重复
        List<RecruitLabelManage> descriptions = list(new LambdaQueryWrapper<RecruitLabelManage>()
                .eq(RecruitLabelManage::getDescription, labelVo.getDescription())
                .eq(RecruitLabelManage::getType, labelVo.getType())
                .ne(RecruitLabelManage::getId, id));
        if (CollUtil.isNotEmpty(descriptions)) {
            return BaseResult.ofFail(HrErrorCode.THE_TAG_ALREADY_EXISTS);
        }

        BeanUtils.copyProperties(labelVo, label);
        updateById(label);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> enable(List<Long> ids) {
        update(new LambdaUpdateWrapper<RecruitLabelManage>()
                .set(RecruitLabelManage::getStatus, Boolean.TRUE)
                .in(RecruitLabelManage::getId, ids));
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> disable(List<Long> ids) {
        update(new LambdaUpdateWrapper<RecruitLabelManage>()
                .set(RecruitLabelManage::getStatus, Boolean.FALSE)
                .in(RecruitLabelManage::getId, ids));
        // 删除被禁用的标签引用
        labelRelationService.remove(new LambdaQueryWrapper<RecruitInterviewLabelRelation>()
                .in(RecruitInterviewLabelRelation::getLabelId, ids));
        return BaseResult.ofSuccess();
    }
}
