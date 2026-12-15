package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailTemplateMapper;
import com.huake.erp.edm.dao.umail.EdmUmailTemplateShareMapper;
import com.huake.erp.edm.dao.umail.EdmUmailTemplateVariableConfigMapper;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplate;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateShare;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateVariableConfig;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplateSaveReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplatePageResp;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * UMail模板管理服务
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Service
public class EdmUmailTemplateService extends ServiceImpl<EdmUmailTemplateMapper, EdmUmailTemplate> {

    @Resource
    private EdmUmailTemplateShareMapper templateShareMapper;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private EdmUmailTemplateVariableConfigMapper variableConfigMapper;

    /**
     * 分页查询模板列表
     *
     * @param req 查询条件
     * @return 分页结果
     */
    public Page<EdmUmailTemplatePageResp> getPage(EdmUmailTemplatePageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<EdmUmailTemplatePageResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<EdmUmailTemplatePageResp> result = baseMapper.getPage(page, req);
        List<EdmUmailTemplatePageResp> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 批量查询列表缩略图
            List<Long> templateIds = records.stream().map(EdmUmailTemplatePageResp::getId).collect(Collectors.toList());
            Map<Long, List<BizFileResp>> fileMap = fileRelatedSearchService
                    .getFullFileMapByObjId(templateIds, FileObjTypeEnum.UMAIL_TEMPLATE_COVER.getObjType());
            records.forEach(r -> r.setCoverImages(fileMap.get(r.getId())));
        }
        return result;
    }

    /**
     * 查询模板详情
     *
     * @param id 模板ID
     * @return 模板详情
     */
    public BaseResult<EdmUmailTemplateDetailResp> getDetail(Long id) {
        EdmUmailTemplate template = baseMapper.selectById(id);
        // 模板属于其它组织时按无数据处理，避免用其它组织的id查看模板
        if (Objects.isNull(template) || !Objects.equals(template.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
        }

        EdmUmailTemplateDetailResp resp = new EdmUmailTemplateDetailResp();
        BeanUtils.copyProperties(template, resp);

        // 查询共享用户列表
        List<UserIdName> shareUserIds = templateShareMapper.selectByTemplateId(id);
        resp.setShareUsers(shareUserIds);

        // 查询模板变量
        List<EdmUmailTemplateVariableConfig> variables = variableConfigMapper.selectList(new LambdaQueryWrapper<EdmUmailTemplateVariableConfig>()
                .in(EdmUmailTemplateVariableConfig::getTemplateId, id));
        resp.setVariables(variables);
        // 查询文件关系
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjId(id);
        resp.setBizFileRespList(fileResps);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 新增/保存模板
     *
     * @param req 模板信息
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailTemplate> insertTemplate(EdmUmailTemplateSaveReq req) {
        // 1. 保存到本地数据库
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmUmailTemplate template = new EdmUmailTemplate();
        template.setName(req.getName());
        template.setSubject(req.getSubject());
        template.setContent(req.getContent());
        template.setType(req.getType() != null ? req.getType() : 1); // 默认普通模板
        template.setDescription(req.getDescription());
        template.setCreateBy(user.getUserId());
        Date now = new Date();
        template.setCreateTime(now);
        template.setUpdateBy(user.getUserId());
        template.setUpdateTime(now);
        template.setOrgId(user.getOrgId());
        template.setTenantId(user.getTenantId());
        template.setEstimatedPoints(estimateMaxPointsPerEmail(req.getContent()));
        baseMapper.insert(template);

        // 2. 处理共享用户
        if (CollUtil.isNotEmpty(req.getShareUserIds())) {
            saveShareUsers(template.getId(), req.getShareUserIds());
        }
        // 3.处理模板变量
        List<EdmUmailTemplateVariableConfig> variables = EdmUmailTemplateVariableSupport.buildTemplateVariableConfigs(
                req.getSubject(), req.getContent(), req.getVariables(), template.getId(), user.getTenantId());
        if (CollUtil.isNotEmpty(variables)) {
            variableConfigMapper.insert(variables);
        }
        // 4.保存文件关系
        sysFileService.updateFileRelated(req.getFileReq(), template.getId());
        return BaseResult.ofSuccess(template);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailTemplate> updateTemplate(EdmUmailTemplateSaveReq req) {
        EdmUmailTemplate template = baseMapper.selectById(req.getId());
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 更新本地记录
        template.setName(req.getName());
        template.setSubject(req.getSubject());
        template.setContent(req.getContent());
        template.setType(req.getType());
        template.setDescription(req.getDescription());
        template.setUpdateBy(user.getUserId());
        template.setUpdateTime(new Date());
        template.setEstimatedPoints(estimateMaxPointsPerEmail(req.getContent()));
        baseMapper.updateById(template);

        // 更新共享用户
        templateShareMapper.delete(new LambdaQueryWrapper<EdmUmailTemplateShare>()
                .eq(EdmUmailTemplateShare::getTemplateId, req.getId()));
        if (CollUtil.isNotEmpty(req.getShareUserIds())) {
            saveShareUsers(req.getId(), req.getShareUserIds());
        }
        // 更新模板变量
        List<EdmUmailTemplateVariableConfig> variables = EdmUmailTemplateVariableSupport.buildTemplateVariableConfigs(
                req.getSubject(), req.getContent(), req.getVariables(), template.getId(), user.getTenantId());
        variableConfigMapper.delete(new LambdaQueryWrapper<EdmUmailTemplateVariableConfig>()
                .eq(EdmUmailTemplateVariableConfig::getTemplateId, req.getId()));
        if (CollUtil.isNotEmpty(variables)) {
            variableConfigMapper.insert(variables);
        }
        // 3.保存文件关系
        sysFileService.updateFileRelated(req.getFileReq(), template.getId());
        return BaseResult.ofSuccess(template);
    }

    /**
     * 删除模板
     *
     * @param idList 模板ID列表
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 查询模板信息
        List<EdmUmailTemplate> templates = baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(templates)) {
            return BaseResult.ofFail(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
        }

        // 删除共享记录
        templateShareMapper.delete(new LambdaQueryWrapper<EdmUmailTemplateShare>()
                .in(EdmUmailTemplateShare::getTemplateId, idList));
        // 删除模板变量
        variableConfigMapper.delete(new LambdaQueryWrapper<EdmUmailTemplateVariableConfig>()
                .in(EdmUmailTemplateVariableConfig::getTemplateId, idList));
        // 删除文件关系
        sysFileService.deleteFileByObjIds(idList);
        // 删除本地记录
        baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 复制模板
     *
     * @param id 模板ID
     * @return 复制结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailTemplate> copy(Long id) {
        EdmUmailTemplate original = baseMapper.selectById(id);
        if (Objects.isNull(original)) {
            return BaseResult.ofFail(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmUmailTemplate newTemplate = new EdmUmailTemplate();
        BeanUtils.copyProperties(original, newTemplate);
        newTemplate.setId(IdWorker.getId());
        newTemplate.setCreateBy(user.getUserId());
        Date now = new Date();
        newTemplate.setCreateTime(now);
        newTemplate.setUpdateBy(user.getUserId());
        newTemplate.setUpdateTime(now);
        baseMapper.insert(newTemplate);
        // 复制模板变量
        List<EdmUmailTemplateVariableConfig> variables = variableConfigMapper.selectList(new LambdaQueryWrapper<EdmUmailTemplateVariableConfig>()
                .eq(EdmUmailTemplateVariableConfig::getTemplateId, id));
        if (CollUtil.isNotEmpty(variables)) {
            variables.forEach(v -> {
                v.setId(IdWorker.getId());
                v.setTemplateId(newTemplate.getId());
            });
            variableConfigMapper.insert(variables);
        }
        // 复制文件关系
        List<BizFileReq> fileReqList = new ArrayList<>();
        // 附件处理
        List<BizFileResp> oldCoverBizFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.UMAIL_TEMPLATE_COVER.getObjType());
        if (CollUtil.isNotEmpty(oldCoverBizFiles)) {
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setObjId(newTemplate.getId());
            bizFileReq.setObjType(FileObjTypeEnum.UMAIL_TEMPLATE_COVER.getObjType());
            bizFileReq.copyFileRelated(oldCoverBizFiles, FileObjTypeEnum.UMAIL_TEMPLATE_COVER.getObjType(), newTemplate.getId(), user.getUserId());
            fileReqList.add(bizFileReq);
        }
        List<BizFileResp> oldContentBizFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.UMAIL_TEMPLATE_CONTENT.getObjType());
        if (CollUtil.isNotEmpty(oldContentBizFiles)) {
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setObjId(newTemplate.getId());
            bizFileReq.setObjType(FileObjTypeEnum.UMAIL_TEMPLATE_CONTENT.getObjType());
            bizFileReq.copyFileRelated(oldCoverBizFiles, FileObjTypeEnum.UMAIL_TEMPLATE_CONTENT.getObjType(), newTemplate.getId(), user.getUserId());
            fileReqList.add(bizFileReq);
        }
        sysFileService.updateFileRelated(fileReqList);
        return BaseResult.ofSuccess(newTemplate);
    }

    /**
     * 获取模板的共享用户ID列表
     *
     * @param templateId 模板ID
     * @return 用户ID列表
     */
    private List<Long> getShareUserIds(Long templateId) {
        LambdaQueryWrapper<EdmUmailTemplateShare> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailTemplateShare::getTemplateId, templateId);
        List<EdmUmailTemplateShare> shares = templateShareMapper.selectList(wrapper);
        return shares.stream().map(EdmUmailTemplateShare::getUserId).collect(Collectors.toList());
    }

    /**
     * 保存模板共享用户
     *
     * @param templateId 模板ID
     * @param userIds    用户ID列表
     */
    private void saveShareUsers(Long templateId, List<Long> userIds) {
        List<EdmUmailTemplateShare> shares = new ArrayList<>();
        for (Long userId : userIds) {
            EdmUmailTemplateShare share = new EdmUmailTemplateShare();
            share.setId(IdWorker.getId());
            share.setTemplateId(templateId);
            share.setUserId(userId);
            shares.add(share);
        }
        templateShareMapper.insertBatch(shares);
    }

    /**
     * 估算单封邮件最大扣减营销点数
     * 规则：每100KB扣1点，超出部分按100KB向上取整
     */
    private int estimateMaxPointsPerEmail(String content) {
        int maxBytes = 0;
        if (StrUtil.isBlank(content)) {
            return maxBytes;
        }
        maxBytes = content.getBytes(StandardCharsets.UTF_8).length;
        return Math.max((int) Math.ceil((double) maxBytes / 102400D), 1);
    }
}
