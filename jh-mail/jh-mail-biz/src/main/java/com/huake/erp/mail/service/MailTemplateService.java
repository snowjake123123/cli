package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.api.dto.BizFileReqAndObjIdDto;
import com.huake.erp.file.api.feign.RemoteFileRelatedSearchService;
import com.huake.erp.file.api.feign.RemoteSysFileRelatedService;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.file.api.message.FileMessage;
import com.huake.erp.mail.dao.MailTemplateMapper;
import com.huake.erp.mail.entity.MailTemplate;
import com.huake.erp.mail.enums.MailTemplateTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.MailCommonSortVo;
import com.huake.erp.mail.vo.MailTemplateMigrateReqVo;
import com.huake.erp.mail.vo.MailTemplateMigrateRespVo;
import com.huake.erp.mail.vo.MailTemplateReqVo;
import com.huake.erp.mail.vo.MailTemplateVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 邮件模板信息表(MailTemplate)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-07
 */
@Service
public class MailTemplateService extends ServiceImpl<MailTemplateMapper, MailTemplate> {

    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private RemoteSysFileRelatedService remoteSysFileRelatedService;

    @Resource
    private RemoteFileRelatedSearchService remoteFileRelatedSearchService;

    @Resource
    private MailTemplateMapper mailTemplateMapper;
    @Resource
    private OutboxService outboxService;

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    public BaseResult<MailTemplateVo> queryDetailById(Long templateId) {
        MailTemplateVo templateVo = getMailTemplateById(templateId);
        templateVo.setFileResp(remoteFileRelatedSearchService.getFullFileByObjId(templateId).getData());
        return BaseResult.ofSuccess(templateVo);
    }

    private MailTemplateVo getMailTemplateById(Long templateId) {
        MailTemplateVo mailTemplateVo = mailTemplateMapper.queryById(templateId);
        if (Objects.isNull(mailTemplateVo)) {
            throw new ServiceException(MailErrorCode.MAIL_TEMPLATE_NO_EXIST);
        }
        return mailTemplateVo;
    }

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailTemplateVo>> getPage(MailTemplateReqVo reqVo) {
        int pageNum = reqVo.getPageNum();
        int pageSize = reqVo.getPageSize();
        Page<MailTemplateVo> page = new Page<>(pageNum, pageSize);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(mailTemplateMapper.getList(page, reqVo));
    }


    /**
     * 列表查询
     *
     * @param reqVo 查询参数
     * @return #{@link MailTemplateVo}
     */
    public BaseResult<List<MailTemplateVo>> getList(MailTemplateReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(mailTemplateMapper.getList(reqVo));
    }

    /**
     * 新增数据
     *
     * @param mailTemplate 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(MailTemplateVo mailTemplate) {
        Long accountId = mailTemplate.getAccountId();
        if (MailTemplateTypeEnum.PERSON.getKey() == mailTemplate.getTemplateType()
                && mailTemplate.getAccountId() == null) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_NOT_NULL);
        }
        boolean templateNameUnique = checkTemplateNameUnique(mailTemplate);
        if (Boolean.FALSE.equals(templateNameUnique)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_TEMPLATE_EXIST);
        }
        // 默认 非默认邮箱品牌
        SecurityUserInfo user = SecurityUtil.getUser();
        mailTemplate.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        mailTemplate.setOrgId(user.getOrgId());
        mailTemplate.setUseFrequency(0);
        mailTemplate.setCreateTime(new Date());
        // 获取模板最大序号
        Integer maxSort = baseMapper.getMaxSort(accountId, mailTemplate.getTemplateType(), user.getOrgId());
        maxSort = ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE;
        mailTemplate.setTemplateOrder(maxSort);
        int insert = this.mailTemplateMapper.insert(mailTemplate);
        if (insert > 0) {
            BizFileReq fileReq = mailTemplate.getFileReq();
            fileReq.setObjId(mailTemplate.getTemplateId());
            outboxService.sendMessage(mailTemplate.getFileReq(), FileMessage.updateFileRelatedSimple());
//            remoteSysFileService.updateFileRelatedSimple(mailTemplate.getFileReq());
        }
        return BaseResult.ofSuccess(insert);
    }


    /**
     * 更新邮件模板使用次数
     *
     * @param templateId 模板id
     * @return boolean
     */
    public BaseResult<Boolean> updateTemplateUseFrequency(Long templateId) {
        MailTemplateVo template = getMailTemplateById(templateId);
        if (template.getUseFrequency() == null) {
            template.setUseFrequency(0);
        }
        LambdaUpdateWrapper<MailTemplate> queryWrapper = new LambdaUpdateWrapper<>();
        queryWrapper.set(MailTemplate::getUseFrequency, template.getUseFrequency() + 1);
        queryWrapper.eq(MailTemplate::getTemplateId, templateId);
        return BaseResult.ofSuccess(super.update(queryWrapper));
    }


    private boolean checkTemplateNameUnique(MailTemplate mailTemplate) {
        // 校验邮箱设置项是否存在
        LambdaQueryWrapper<MailTemplate> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailTemplate::getTemplateName, mailTemplate.getTemplateName());
        queryWrapper.eq(MailTemplate::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        queryWrapper.eq(MailTemplate::getOrgId, SecurityUtil.getUser().getOrgId());
        queryWrapper.eq(MailTemplate::getTemplateType, mailTemplate.getTemplateType());
        // 个人模板
        if (MailTemplateTypeEnum.PERSON.getKey() == mailTemplate.getTemplateType()) {
            queryWrapper.eq(MailTemplate::getAccountId, mailTemplate.getAccountId());
        }
        if (Objects.nonNull(mailTemplate.getTemplateId())) {
            queryWrapper.ne(MailTemplate::getTemplateId, mailTemplate.getTemplateId());
        }
        MailTemplate one = super.getOne(queryWrapper);
        return one == null;
    }


    /**
     * 修改数据
     *
     * @param mailTemplate 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(MailTemplateVo mailTemplate) {
        boolean templateNameUnique = checkTemplateNameUnique(mailTemplate);
        if (!templateNameUnique) {
            return BaseResult.ofFail(MailErrorCode.MAIL_TEMPLATE_EXIST);
        }
        MailTemplateVo templateVo = getMailTemplateById(mailTemplate.getTemplateId());
        BeanUtil.copyProperties(mailTemplate, templateVo);

        int updated = this.mailTemplateMapper.updateById(templateVo);
        if (updated > 0) {
            outboxService.sendMessage(mailTemplate.getFileReq(), FileMessage.updateFileRelatedSimple());
//            remoteSysFileService.updateFileRelatedSimple(mailTemplate.getFileReq());
        }
        return BaseResult.ofSuccess(updated);
    }

    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        int deleted = baseMapper.deleteByIds(ids);
        if (deleted > 0) {
            remoteSysFileRelatedService.deleteFileRelatedByObjIds(ids);
        }
        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 设置默认邮箱模板
     *
     * @param templateId 主键
     * @return 是否成功
     */
    public BaseResult<Object> setDefault(Long templateId) {
        MailTemplateVo templateVo = queryDetailById(templateId).getData();
        if (Objects.equals(NormalDeleteEnum.NORMAL.getKey(), templateVo.getIsDefault())) {
            return BaseResult.ofSuccess();
        }
        baseMapper.updateDefaultMailTemplate(templateId, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 根据账号ID物理删除模板
     *
     * @param accountId 账号ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAccountId(Long accountId) {
        // 先查询出ID，删除关联文件
        List<MailTemplate> templates = baseMapper.selectList(new LambdaQueryWrapper<MailTemplate>().eq(MailTemplate::getAccountId, accountId));
        if (CollUtil.isNotEmpty(templates)) {
            List<Long> ids = templates.stream().map(MailTemplate::getTemplateId).toList();
            deleteByIds(ids);
        }
    }

    /**
     * 邮箱模板排序
     *
     * @return 排序结果
     */
    public Boolean sort(List<MailCommonSortVo> sortVos) {
        if (CollUtil.isEmpty(sortVos)) {
            return false;
        }
        List<Long> ids = sortVos.stream().map(MailCommonSortVo::getId).collect(Collectors.toList());
        List<MailTemplate> templateList = mailTemplateMapper.selectByIds(ids);
        if (CollUtil.isEmpty(templateList)) {
            return false;
        }

        List<Integer> sorts = sortVos.stream().map(MailCommonSortVo::getSortOrder).filter(Objects::nonNull).toList();
        // 从sortVos列表中提取出所有的sort值，并将其存储到sorts列表中
        AtomicInteger minSort = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(sorts)) {
            minSort.set(CollUtil.min(sorts));
        }
        for (MailCommonSortVo sortVo : sortVos) {
            sortVo.setSortOrder(minSort.get());
            minSort.getAndIncrement();
        }
        return baseMapper.sortTemplate(sortVos) > 0;
    }


    /**
     * 迁移邮件模板
     *
     * @param reqVo 迁移参数
     * @return 迁移结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailTemplateMigrateRespVo> migrate(MailTemplateMigrateReqVo reqVo) {
        MailTemplateMigrateRespVo respVo = new MailTemplateMigrateRespVo();
        Set<String> failTemplates = new HashSet<>();
        int successCount = 0;
        int failCount = 0;

        // 查询目标账号已有的模板，用于校验重名
        LambdaQueryWrapper<MailTemplate> targetQuery = new LambdaQueryWrapper<>();
        targetQuery.eq(MailTemplate::getAccountId, reqVo.getTargetAccountId());
        targetQuery.eq(MailTemplate::getOrgId, SecurityUtil.getUser().getOrgId());
        targetQuery.eq(MailTemplate::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<MailTemplate> targetExistTemplates = baseMapper.selectList(targetQuery);
        Set<String> existTemplateNames = targetExistTemplates.stream().map(MailTemplate::getTemplateName).collect(Collectors.toSet());

        // 查询要迁移的源模板
        List<MailTemplate> sourceTemplates = baseMapper.selectByIds(reqVo.getTemplateIds());

        Long userId = SecurityUtil.getUser().getOriginalUser().getUserId();
        Date currentTime = new Date();

        for (MailTemplate template : sourceTemplates) {
            // 校验重名
            if (existTemplateNames.contains(template.getTemplateName())) {
                failTemplates.add(template.getTemplateName());
                failCount++;
                continue;
            }

            if (Boolean.TRUE.equals(reqVo.getIsKeep())) {
                // 复制模板
                copyTemplate(reqVo, template, userId, currentTime, existTemplateNames);
            } else {
                // 移动模板
                moveTemplate(reqVo, template, userId, currentTime, existTemplateNames);
            }
            successCount++;
        }

        respVo.setSuccessCount(successCount);
        respVo.setFailCount(failCount);
        respVo.setFailTemplates(failTemplates);
        return BaseResult.ofSuccess(respVo);
    }

    private void moveTemplate(MailTemplateMigrateReqVo reqVo, MailTemplate template, Long userId, Date currentTime, Set<String> existTemplateNames) {
        // 不保留原记录 (Move)
        LambdaUpdateWrapper<MailTemplate> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(MailTemplate::getAccountId, reqVo.getTargetAccountId())
                .set(MailTemplate::getIsDefault, NormalDeleteEnum.DELETED.getKey())
                .set(MailTemplate::getUpdateBy, userId)
                .set(MailTemplate::getUpdateTime, currentTime)
                .set(MailTemplate::getCreateBy, userId)
                .set(MailTemplate::getCreateTime, currentTime)
                .eq(MailTemplate::getTemplateId, template.getTemplateId());
        baseMapper.update(null, updateWrapper);

        // 更新名字集合
        existTemplateNames.add(template.getTemplateName());
    }

    private void copyTemplate(MailTemplateMigrateReqVo reqVo, MailTemplate template, Long userId, Date currentTime, Set<String> existTemplateNames) {
        // 保留原记录 (Copy)
        MailTemplateVo templateVo = getMailTemplateById(template.getTemplateId());
        templateVo.setFileResp(remoteFileRelatedSearchService.getFullFileByObjId(template.getTemplateId()).getData());

        MailTemplate mailTemplate = new MailTemplate();
        BeanUtil.copyProperties(templateVo, mailTemplate);
        mailTemplate.setTemplateId(null);
        mailTemplate.setAccountId(reqVo.getTargetAccountId());
        mailTemplate.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        mailTemplate.setCreateBy(userId);
        mailTemplate.setCreateTime(currentTime);
        mailTemplate.setUpdateBy(userId);
        mailTemplate.setUpdateTime(currentTime);

        this.mailTemplateMapper.insert(mailTemplate);

        // 处理附件关联
        if (CollUtil.isNotEmpty(templateVo.getFileResp())) {
            BizFileReq fileReq = new BizFileReq().withAddFileIdList(
                    templateVo.getFileResp().stream().map(BizFileResp::getFileId).toList()
            );
            BizFileReqAndObjIdDto bizFileDto = BizFileReqAndObjIdDto.builder()
                    .fileReq(fileReq).objId(mailTemplate.getTemplateId())
                    .build();
            outboxService.sendMessage(bizFileDto, FileMessage.updateFileRelated());
        }

        // insert 之后认为成功，更新已有的名字集合
        existTemplateNames.add(mailTemplate.getTemplateName());
    }

}
