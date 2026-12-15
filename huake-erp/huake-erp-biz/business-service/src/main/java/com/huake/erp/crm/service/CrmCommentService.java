package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCommentMapper;
import com.huake.erp.crm.entity.CrmComment;
import com.huake.erp.crm.vo.req.CrmCommentAddVo;
import com.huake.erp.crm.vo.req.CrmCommentEditVo;
import com.huake.erp.crm.vo.req.CrmCommentReqVo;
import com.huake.erp.crm.vo.resp.CrmCommentPageVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.service.SysAccountService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 客户点评相关信息服务层
 *
 * @author yuan.y
 * @since 2022-11-29
 */
@Service
public class CrmCommentService extends ServiceImpl<CrmCommentMapper, CrmComment> {

    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private SysAccountService sysAccountService;

    /**
     * 新增客户点评相关信息
     *
     * @param crmCommentAddVo 新增对象
     * @return 是否成功
     */
    public BaseResult<Object> save(CrmCommentAddVo crmCommentAddVo) {
        // 保存信息
        CrmComment crmComment = new CrmComment();
        BeanUtil.copyProperties(crmCommentAddVo, crmComment);
        baseMapper.insert(crmComment);
        return BaseResult.ofSuccess(CommonErrorCode.OPERATION_SUCCEEDED);
    }

    /**
     * 删除客户点评相关信息(仅可删除当前登录用户的评论)
     *
     * @param id 点评id
     * @return 是否成功
     */
    public BaseResult<Object> delete(String id) {
        CrmComment crmComment = baseMapper.selectById(id);
        // 获取当前登录用户信息，判断是否是当前评论人的上级主管
        //获取当前登录人的所有下级
        if (checkIsLeader(crmComment.getCreateBy())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOM_NOT_MODIFIABLE_COMMENT);
        }
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess(CommonErrorCode.DELETED_SUCCESSFULLY);
    }

    private boolean checkIsLeader(Long createBy) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> subUserIds = sysUserMapper.selectLeaderSelfAndSubUserIds(user.getUserId(), user.getOrgId(),
                user.getTenantId());
        return !Objects.equals(createBy, user.getUserId()) && !CollUtil.contains(subUserIds, createBy);
    }

    /**
     * 修改客户点评相关内容(仅可修改当前登录用户的评论)
     *
     * @param id               点评id
     * @param crmCommentEditVo 修改参数对象
     * @return 修改后的评论
     */
    public BaseResult<CrmComment> update(String id, CrmCommentEditVo crmCommentEditVo) {
        CrmComment crmComment = baseMapper.selectById(id);
        if (ObjectUtil.isNull(crmComment)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOM_COMMENT_NOT_EXIST);
        }
        // 获取当前登录用户信息，判断当前修改的评论是当前登录用户创建的
        Long userId = SecurityUtil.getUser().getUserId();
        if (!Objects.equals(crmComment.getCreateBy(), userId)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOM_NOT_MODIFIABLE_COMMENT);
        }
        BeanUtil.copyProperties(crmCommentEditVo, crmComment);
        crmComment.setUpdateBy(userId);
        crmComment.setUpdateTime(new Date());
        baseMapper.updateById(crmComment);
        return BaseResult.ofSuccess(crmComment);
    }

    /**
     * 分页查询客户点评相关内容列表
     *
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评相关内容列表
     */
    public BaseResult<Page<CrmCommentPageVo>> page(CrmCommentReqVo crmCommentReqVo) {
        Integer pageNum = crmCommentReqVo.getPageNum();
        Integer pageSize = crmCommentReqVo.getPageSize();
        Page<CrmCommentPageVo> page = new Page<>(pageNum, pageSize);
        Page<CrmCommentPageVo> iPage = baseMapper.page(page, crmCommentReqVo);
        List<CrmCommentPageVo> records = iPage.getRecords();
        List<Long> createUserIds = records.stream().map(CrmCommentPageVo::getCreateBy).toList();
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(createUserIds);
        for (CrmCommentPageVo commentPageVo : records) {
            commentPageVo.setUserAvatar(userAvatarMap.getOrDefault(commentPageVo.getCreateBy(), ""));
        }
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询全部客户点评相关信息列表
     *
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评相关内容列表
     */
    public BaseResult<List<CrmCommentPageVo>> findAll(CrmCommentReqVo crmCommentReqVo) {
        List<CrmCommentPageVo> commentList = baseMapper.findAll(crmCommentReqVo);
        List<Long> createUserIds = commentList.stream().map(CrmCommentPageVo::getCreateBy).toList();
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(createUserIds);
        for (CrmCommentPageVo commentPageVo : commentList) {
            commentPageVo.setUserAvatar(userAvatarMap.getOrDefault(commentPageVo.getCreateBy(), ""));
        }
        return BaseResult.ofSuccess(commentList);
    }

    /**
     * 根据id查询点评信息
     *
     * @param id 点评id
     * @return 点评信息
     */
    public BaseResult<CrmCommentPageVo> findById(String id) {
        CrmCommentPageVo crmCommentPageVo = baseMapper.findById(id);
        if (Objects.nonNull(crmCommentPageVo)) {
            Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(Lists.newArrayList(crmCommentPageVo.getCreateBy()));
            crmCommentPageVo.setUserAvatar(userAvatarMap.getOrDefault(crmCommentPageVo.getCreateBy(), ""));
        }
        return BaseResult.ofSuccess(crmCommentPageVo);
    }

    /**
     * 根据客户id删除相关点评
     *
     * @param customerIds 客户ids
     * @return 是否成功
     */
    public BaseResult<String> deleteByCustomerId(List<Long> customerIds) {
        if (ObjectUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        baseMapper.batchDeleteByCustomerId(customerIds);
        return BaseResult.ofSuccess();
    }
}
