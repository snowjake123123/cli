package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmEmailSendingMapper;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.edm.entity.EdmEmailCampaignVo;
import com.huake.erp.edm.utils.MailTemplateHelper;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmEmailCampaign;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件营销活动发送记录表(EdmEmailSending)表服务实现类
 *
 * @author makejava
 * @since 2024-07-03
 */
@Service
public class EdmEmailSendingService extends ServiceImpl<EdmEmailSendingMapper, EdmEmailSending> {
    @Resource
    private EdmEmailCampaignService edmEmailCampaignService;

    /**
     * 通过ID查询单条数据
     * 后台发信线程无登录上下文，不能在此处取当前用户
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<EdmEmailSending> getEdmEmailSendingById(Long id) {
        EdmEmailSending edmEmailSending = baseMapper.getEdmEmailSendingById(id);
        if (Objects.isNull(edmEmailSending)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmEmailSending);
    }

    /**
     * 通过ID查询单条数据，按当前登录用户的组织过滤
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<EdmEmailSending> getEdmEmailSendingByIdForCurrentOrg(Long id) {
        BaseResult<EdmEmailSending> result = getEdmEmailSendingById(id);
        // 发送记录属于其它组织时按无数据处理
        if (!result.isSuccess() || !Objects.equals(result.getData().getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return result;
    }

    /**
     * 新增数据
     *
     * @param edmEmailSending 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailSending> insert(EdmEmailSending edmEmailSending) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        edmEmailSending.setOrgId(orgId);
        edmEmailSending.setId(IdWorker.getId());
        baseMapper.insert(edmEmailSending);
        return BaseResult.ofSuccess(edmEmailSending);
    }

    /**
     * 修改数据
     *
     * @param edmEmailSending 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailSending> update(EdmEmailSending edmEmailSending) {
        baseMapper.updateById(edmEmailSending);
        return BaseResult.ofSuccess(edmEmailSending);
    }

    /**
     * 通过主键删除数据
     *
     * @return 是否成功
     */

    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<EdmEmailSending> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmEmailSending::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), EdmEmailSending::getId, idList);
        int delete = baseMapper.update(lqw);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public Page<EdmEmailSending> getPage(EdmEmailCampaignSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<EdmEmailSending> page = new Page<>(pageNum, pageSize);
        Page<EdmEmailSending> results = baseMapper.getPage(page, searchVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        results.getRecords().forEach(emailSending -> {
            int times = baseMapper.selectList(new LambdaQueryWrapper<EdmEmailSending>()
                            .eq(EdmEmailSending::getTenantId, user.getTenantId())
                            .eq(EdmEmailSending::getOrgId, user.getOrgId())
                            .eq(EdmEmailSending::getEmail, emailSending.getEmail()))
                    .stream().map(EdmEmailSending::getCampaignId).collect(Collectors.toSet()).size();
            emailSending.setEmail(emailSending.getEmail() + "<br>营销:" + times + "次");
        });
        return results;
    }

    /**
     * 根据EDM邮件发送记录获取邮件营销活动列表。
     * <p>
     * 本方法通过搜索条件（邮件地址）查询已发送的EDM邮件记录，进而获取这些邮件所对应的营销活动ID，
     * 最终根据这些活动ID查询并返回相应的营销活动详情。
     *
     * @param searchVo 搜索条件对象，包含要查询的邮件地址。
     * @return 返回包含EDM邮件营销活动详情的列表。如果查询不到任何活动，列表可能为空。
     */
    public BaseResult<List<EdmEmailCampaignVo>> getList(EdmEmailSending searchVo) {
        // 根据邮件地址查询已发送的EDM邮件记录
        List<EdmEmailSending> edmEmailSendings = baseMapper.selectList(new LambdaQueryWrapper<EdmEmailSending>()
                .eq(EdmEmailSending::getEmail, searchVo.getEmail()));

        // 提取所有查询到的EDM邮件记录对应的营销活动ID
        Set<Long> campaignIds = edmEmailSendings.stream()
                .map(EdmEmailSending::getCampaignId)
                .collect(Collectors.toSet());

        // 根据活动ID列表查询并返回相应的EDM邮件营销活动详情
        return edmEmailCampaignService.getEdmEmailCampaignById(campaignIds.stream().toList());
    }

    /**
     * 根据条件查询EDM邮件发送详情，并填充邮件模板内容。
     *
     * @param searchVo 查询条件对象，包含邮件发送的campaignId和email。
     * @return 返回查询结果的BaseResult对象，其中包含List<EdmEmailSending>类型的邮件发送详情列表。
     */
    public BaseResult<List<EdmEmailSending>> getListDetail(EdmEmailSending searchVo) {
        // 根据campaignId和email查询符合条件的邮件发送记录
        List<EdmEmailSending> edmEmailSendings = baseMapper.selectList(new LambdaQueryWrapper<EdmEmailSending>()
                .eq(EdmEmailSending::getCampaignId, searchVo.getCampaignId()).eq(EdmEmailSending::getEmail, searchVo.getEmail()));

        // 根据campaignId查询对应的邮件营销活动内容
        EdmEmailCampaign edmEmailCampaign = edmEmailCampaignService.getEdmCampaignById(searchVo.getCampaignId());

        // 遍历查询到的邮件发送记录，如果找到对应的邮件营销活动内容，则替换邮件内容中的占位符
        edmEmailSendings.forEach(edmEmailSending -> {
            if (Objects.nonNull(edmEmailCampaign)) {
                // 构建用于替换占位符的数据映射
                Map<String, String> dataMap = new HashMap<>();
                dataMap.put(EdmEmailCampaignService.CONTACT_NAME, edmEmailSending.getContactName());
                dataMap.put(EdmEmailCampaignService.CUSTOMER_NAME, edmEmailSending.getCustomerName());
                dataMap.put(EdmEmailCampaignService.NAME, edmEmailSending.getCustomerName());

                // 使用邮件营销活动内容和数据映射替换邮件内容中的占位符
                String replacedTemplate = MailTemplateHelper.replacePlaceholders(edmEmailCampaign.getContent(), dataMap);

                // 更新邮件发送记录中的邮件内容
                edmEmailSending.setContent(replacedTemplate);
            }
        });

        // 返回处理后的邮件发送详情列表
        return BaseResult.ofSuccess(edmEmailSendings);
    }

    public BaseResult<Set<String>> getCountry(Long id) {
        List<EdmEmailSending> edmEmailSendings = baseMapper.selectList(new LambdaQueryWrapper<EdmEmailSending>()
                .eq(EdmEmailSending::getCampaignId, id).in(EdmEmailSending::getSendStatus, 1, 2));
        return BaseResult.ofSuccess(edmEmailSendings.stream().map(EdmEmailSending::getCountry).filter(Objects::nonNull)
                .collect(Collectors.toSet()));
    }

    public void updateSendStatus(EdmEmailSending emailSending) {
        baseMapper.updateSendStatus(emailSending);
    }


    /**
     * 更新edm营销发送记录最后打开时间和打开次数
     * ps: 这里冗余是为了方便列表查询和排序
     *
     * @param sendId 邮件的唯一标识符
     */
    public void updateOpenStatus(Long sendId, Integer status, Date openTime) {
        baseMapper.updateOpenStatus(sendId, status, openTime);
    }


}
