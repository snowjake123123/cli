package com.huake.erp.edm.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.dao.EdmMailTemplateTagMapper;
import com.huake.erp.model.edm.entity.EdmMailTemplateTag;
import com.huake.erp.model.edm.vo.EdmTemplateTagVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 邮件营销模板-标签信息表(EdmMailTemplate)表服务实现类
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Service
public class EdmMailTemplateTagService extends ServiceImpl<EdmMailTemplateTagMapper, EdmMailTemplateTag> implements IService<EdmMailTemplateTag> {


    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateTemplateTag(Long templateId, SecurityUserInfo userInfo, List<EdmTemplateTagVo> tagVoList, Boolean isDelete) {
        if (Boolean.TRUE.equals(isDelete)) {
            deleteTagByTemplateId(templateId);
        }
        if (CollUtil.isNotEmpty(tagVoList)) {
            Long orgId = userInfo.getOrgId();
            List<EdmMailTemplateTag> tags = new ArrayList<>();
            for (EdmTemplateTagVo tagVo : tagVoList) {
                if (Objects.isNull(tagVo.getTagId())) {
                    continue;
                }
                EdmMailTemplateTag templateTag = new EdmMailTemplateTag();
                templateTag.setTemplateId(templateId);
                templateTag.setTagId(tagVo.getTagId());
                templateTag.setOrgId(orgId);
                tags.add(templateTag);
            }
            super.saveBatch(tags);
        }
    }


    /**
     * 根据模板ID删除标签
     *
     * @param templateId 模板ID
     */
    private void deleteTagByTemplateId(Long templateId) {
        baseMapper.deleteTagByTemplateId(templateId);
    }


    /**
     * 根据模板ID删除标签
     *
     * @param tagIds 模板ID
     */
    public void deleteTagByTagIds(List<Long> tagIds, Long orgId) {
        if (CollUtil.isEmpty(tagIds)) {
            return;
        }
        baseMapper.deleteTagByTagIds(tagIds, orgId);
    }


    /**
     * 查询模板标签
     *
     * @param templateIds 模板IDS
     * @return 模板标签
     */
    public List<EdmTemplateTagVo> getTagListByTemplateIds(List<Long> templateIds) {
        return baseMapper.getTagListByTemplateIds(templateIds);
    }

}
