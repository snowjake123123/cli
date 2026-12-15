package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailMergerMapper;
import com.huake.erp.mail.entity.MailMerger;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.mail.vo.MailMergerUpsertVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.feign.RemoteSysContactService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 邮件归并表 服务实现类
 *
 * @author heyangyang
 * @since 2023-09-12
 */
@Service
public class MailMergerService extends ServiceImpl<MailMergerMapper, MailMerger> implements IService<MailMerger> {

    @Resource
    private RemoteSysContactService remoteSysContactService;


    /**
     * 新增邮件归并数据
     *
     * @param mailMergerUpsertVo 邮件归并数据
     * @return 是否成功
     */
    public BaseResult<Boolean> insert(MailMergerUpsertVo mailMergerUpsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 判断发件人是否是客户或业务伙伴的联系人
        String fromAddress = mailMergerUpsertVo.getFromAddress();
        List<SysContactVo> sysContactVos = remoteSysContactService.getContactsByModuleIds(CollUtil.toList(mailMergerUpsertVo.getSourceBillId())).getData();
        if (CollUtil.isNotEmpty(sysContactVos)) {
            for (SysContactVo sysContactVo : sysContactVos) {
                if (CharSequenceUtil.equalsIgnoreCase(sysContactVo.getCommonMail(), fromAddress) || CharSequenceUtil.equalsIgnoreCase(sysContactVo.getAlternativeMail(), fromAddress)) {
                    String descByValue = BizSourceBillTypeEnum.getDescByValue(mailMergerUpsertVo.getSourceBillType());
                    throw new ServiceException(MailErrorCode.E60511, descByValue);
                }
            }
        }

        // 判断数据是否已存在
        LambdaQueryWrapper<MailMerger> lambdaQueryWrapper = new LambdaQueryWrapper<MailMerger>()
                .eq(MailMerger::getMailId, mailMergerUpsertVo.getMailId())
                .eq(MailMerger::getSourceBillId, mailMergerUpsertVo.getSourceBillId())
                .eq(MailMerger::getSourceBillType, mailMergerUpsertVo.getSourceBillType())
                .eq(MailMerger::getOrgId, user.getOrgId());

        if (!Objects.equals(NumberConstants.LONG_ZERO, count(lambdaQueryWrapper))) {
            return BaseResult.ofSuccess();
        }

        MailMerger mailMerger = new MailMerger();
        BeanUtil.copyProperties(mailMergerUpsertVo, mailMerger);
        mailMerger.setCreateBy(user.getUserId());
        mailMerger.setCreateTime(new Date());
        mailMerger.setOrgId(user.getOrgId());
        mailMerger.setTenantId(user.getTenantId());
        return BaseResult.ofSuccess(save(mailMerger));
    }


    /**
     * 根据邮件id查询归并档案信息
     *
     * @param mailIds 邮件的唯一标识符
     * @return 返回一个邮件合并记录的列表
     */
    public List<MailArchiveInfo> getMergerArchiveByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getMergerArchiveByMailIds(mailIds);
    }


    /**
     * 判断是否归并邮件
     *
     * @param mailId 邮件id
     * @return true or false
     */
    public Boolean isMergerMail(Long mailId) {
        return baseMapper.isMergerMail(mailId) > 0;
    }


    /**
     * 根据归并业务id查询归并信息
     *
     * @param sourceBillIds 归并业务ids
     * @return 返回归并信息
     */
    public List<MailMerger> getMergerRecordBySourceBillIds(Set<Long> sourceBillIds) {
        if (CollUtil.isEmpty(sourceBillIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getMergerRecordBySourceBillId(sourceBillIds);
    }


    /**
     * 取消邮件归并
     *
     * @param upsertVo 取消邮件归并数据
     * @return 邮件归并数据
     */
    public BaseResult<Boolean> cancel(MailMergerUpsertVo upsertVo) {
        baseMapper.cancelMerger(upsertVo);
        return BaseResult.ofSuccess(true);
    }


    /**
     * 取消邮件所有归并记录
     *
     * @param mailId 邮件id
     * @return 邮件归并数据
     */
    public BaseResult<Boolean> cancelAll(Long mailId) {
        return BaseResult.ofSuccess(baseMapper.cancelAll(mailId) > 0);
    }


    /**
     * 查询邮件归并提示
     *
     * @param objId  业务ID 客户ID、承运商ID...
     * @param mailId 邮件ID
     * @return 邮件归并数据
     */
    public BaseResult<String> getMergerTips(Long mailId, Long objId) {
        MailMerger mailMerger = baseMapper.getMergerByMailId(mailId, objId);
        if (Objects.nonNull(mailMerger) && CharSequenceUtil.isNotBlank(mailMerger.getCreateByName())) {
            return BaseResult.ofSuccess("此邮件为归并邮件，归并人为" + mailMerger.getCreateByName());
        }
        return BaseResult.ofSuccess("");
    }

    public List<MailMerger> getByCustomerIds(List<Long> customerIds) {
        return baseMapper.getByCustomerIds(customerIds);
    }

    /**
     * 查询被归并引用的邮件ID集合
     * @param accountId 账号ID
     * @return 邮件ID集合
     */
    public List<Long> selectReferencedMailIds(Long accountId) {
        return baseMapper.selectReferencedMailIds(accountId);
    }

    /**
     * 物理删除归并记录
     * @param mailIds 邮件ID集合
     */
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        baseMapper.delete(new LambdaQueryWrapper<MailMerger>().in(MailMerger::getMailId, mailIds));
    }
}
