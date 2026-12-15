package com.huake.erp.edm.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmMailTemplateMapper;
import com.huake.erp.edm.vo.EdmMailTemplateReqVo;
import com.huake.erp.edm.vo.EdmMailTemplateRespVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmMailTemplate;
import com.huake.erp.model.edm.enums.EdmTemplateTypeEnum;
import com.huake.erp.model.edm.vo.EdmMailTemplateSearchVo;
import com.huake.erp.model.edm.vo.EdmTemplateTagVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 邮件营销模板信息表(EdmMailTemplate)表服务实现类
 *
 * @author makejava
 * @since 2024-07-04
 */
@Service
public class EdmMailTemplateService extends ServiceImpl<EdmMailTemplateMapper, EdmMailTemplate> {


    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private EdmMailTemplateTagService edmMailTemplateTagService;

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    public BaseResult<EdmMailTemplateRespVo> getEdmMailTemplateById(Long templateId) {
        EdmMailTemplate edmMailTemplate = baseMapper.selectById(templateId);
        // 模板属于其它组织时按无数据处理
        if (Objects.isNull(edmMailTemplate) || !Objects.equals(edmMailTemplate.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        EdmMailTemplateRespVo templateRespVo = BeanUtil.copyProperties(edmMailTemplate, EdmMailTemplateRespVo.class);
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(templateId), FileObjTypeEnum.EDM_TEMPLATE_ATTACHMENT.getObjType());
        templateRespVo.setFileResp(fileResps);
        // 查询标签对象
        templateRespVo.setTagVoList(edmMailTemplateTagService.getTagListByTemplateIds(Lists.newArrayList(templateId)));
        return BaseResult.ofSuccess(templateRespVo);
    }


    /**
     * 查询邮件营销模板列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public List<EdmMailTemplate> getTemplateList(EdmMailTemplateSearchVo searchVo) {
        Integer templateType = searchVo.getTemplateType();
        if (EdmTemplateTypeEnum.PERSONAL.getKey().equals(templateType)) {
            searchVo.setUserId(SecurityUtil.getUser().getUserId());
        }
        return baseMapper.getTemplateList(searchVo);
    }

    /**
     * 新增邮件营销模板
     *
     * @param templateVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmMailTemplate> insert(EdmMailTemplateReqVo templateVo) {
        List<EdmTemplateTagVo> tagVoList = templateVo.getTagVoList();
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        EdmMailTemplate mailTemplate = BeanUtil.copyProperties(templateVo, EdmMailTemplate.class);
        mailTemplate.setOrgId(userInfo.getOrgId());
        int inserted = baseMapper.insert(mailTemplate);
        if (inserted > 0) {
            edmMailTemplateTagService.saveOrUpdateTemplateTag(mailTemplate.getTemplateId(), userInfo, tagVoList, false);
        }

        // 保存模板内容图片等信息
        sysFileService.updateFileRelated(templateVo.getFileReq(), mailTemplate.getTemplateId());
        return BaseResult.ofSuccess(mailTemplate);
    }


    /**
     * 修改邮件营销模板
     *
     * @param templateVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmMailTemplate> update(EdmMailTemplateReqVo templateVo) {
        EdmMailTemplate edmMailTemplate = getById(templateVo.getTemplateId());
        if (Objects.isNull(edmMailTemplate)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        BeanUtil.copyProperties(templateVo, edmMailTemplate);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (EdmTemplateTypeEnum.COMMON.getKey().equals(templateVo.getTemplateType())) {
            // 公共模板编辑后生成一条新的个人模板
            long templateId = IdWorker.getId();
            edmMailTemplate.setTemplateId(templateId);
            edmMailTemplate.setTemplateType(EdmTemplateTypeEnum.PERSONAL.getKey());
            edmMailTemplate.setCreateBy(user.getUserId());
            edmMailTemplate.setCreateTime(new Date());
            edmMailTemplate.setUpdateBy(user.getUserId());
            edmMailTemplate.setUpdateTime(new Date());

            int updated = baseMapper.insert(edmMailTemplate);
            if (updated > 0) {
                edmMailTemplateTagService.saveOrUpdateTemplateTag(templateId, user, templateVo.getTagVoList(), false);
            }
            // 变更模板内容图片等信息
            sysFileService.updateFileRelated(templateVo.getFileReq(), templateId);
        } else {
            int updated = baseMapper.updateById(edmMailTemplate);
            if (updated > 0) {
                edmMailTemplateTagService.saveOrUpdateTemplateTag(edmMailTemplate.getTemplateId(), user, templateVo.getTagVoList(), true);
            }
            // 变更模板内容图片等信息
            sysFileService.updateFileRelated(templateVo.getFileReq(), edmMailTemplate.getTemplateId());
        }
        return BaseResult.ofSuccess(edmMailTemplate);
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(Integer templateType, List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        if (EdmTemplateTypeEnum.PERSONAL.getKey().equals(templateType)) {
            List<EdmMailTemplate> templates = baseMapper.checkCanDelete(templateType, idList);
            if (CollUtil.isNotEmpty(templates)) {
                Long userId = SecurityUtil.getUser().getUserId();
                List<EdmMailTemplate> notSelfCreateList = templates.stream().filter(t -> !Objects.equals(t.getCreateBy(), userId)).toList();
                if (CollUtil.isNotEmpty(notSelfCreateList)) {
                    return BaseResult.ofFail(EdmErrorCode.CAN_NOT_DEL_TEMPLATE);
                }
            } else {
                return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
            }
        }
        LambdaUpdateWrapper<EdmMailTemplate> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmMailTemplate::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), EdmMailTemplate::getTemplateId, idList)
                .eq(EdmMailTemplate::getTemplateType, templateType);
        int updated = baseMapper.update(lqw);
        if (updated > 0) {
            sysFileRelatedService.deleteFileRelatedByObjIds(idList);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 分页查询邮件营销模板
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<EdmMailTemplateRespVo>> getTemplatePage(EdmMailTemplateSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<EdmMailTemplateRespVo> page = new Page<>(pageNum, pageSize);
        Integer templateType = searchVo.getTemplateType();
        if (EdmTemplateTypeEnum.PERSONAL.getKey().equals(templateType)) {
            searchVo.setUserId(SecurityUtil.getUser().getUserId());
        }
        Page<EdmMailTemplateRespVo> voPage = baseMapper.getTemplatePage(page, searchVo);
        List<EdmMailTemplateRespVo> records = voPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> templateIds = records.stream().map(EdmMailTemplateRespVo::getTemplateId).toList();
            List<EdmTemplateTagVo> tags = edmMailTemplateTagService.getTagListByTemplateIds(templateIds);
            Map<Long, List<EdmTemplateTagVo>> tempTagMap = tags.stream().collect(Collectors.groupingBy(EdmTemplateTagVo::getTemplateId));
            for (EdmMailTemplateRespVo templateRespVo : records) {
                templateRespVo.setTagVoList(tempTagMap.getOrDefault(templateRespVo.getTemplateId(), Lists.newArrayList()));
            }
        }
        return BaseResult.ofSuccess(voPage);
    }


    /**
     * 复制内置模板到指定组织 反射调用 勿删
     *
     * @param tenantId 租户ID，用于确定标签所属的租户范围。
     * @param orgId    组织ID，指定标签将被复制到的目标组织。
     */
    @ReflectionMethod
    public void copyTemplate2Org(Long tenantId, Long orgId) {
        // 查询内置的标签
        List<EdmMailTemplate> templates = baseMapper.queryBuildInTemplate();
        if (CollUtil.isEmpty(templates)) {
            return;
        }
        // 保存
        Date date = new Date();
        for (EdmMailTemplate mailTemplate : templates) {
            mailTemplate.setTemplateId(IdWorker.getId());
            mailTemplate.setTenantId(tenantId);
            mailTemplate.setOrgId(orgId);
            mailTemplate.setCreateBy(CommonConstants.SYSTEM_BY);
            mailTemplate.setCreateTime(date);
            mailTemplate.setUpdateBy(CommonConstants.SYSTEM_BY);
            mailTemplate.setUpdateTime(date);
        }
        baseMapper.insertBatchSomeColumn(templates);
    }

}
