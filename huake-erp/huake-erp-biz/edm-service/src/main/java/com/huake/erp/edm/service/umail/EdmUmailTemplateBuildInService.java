package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailTemplateBuildInMapper;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateBuildIn;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplatePageResp;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * UMail推荐模板管理服务
 *
 * @author lwk
 * @since 2025-03-21
 */
@Slf4j
@Service
public class EdmUmailTemplateBuildInService extends ServiceImpl<EdmUmailTemplateBuildInMapper, EdmUmailTemplateBuildIn> {

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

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
        EdmUmailTemplateBuildIn template = baseMapper.selectById(id);
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
        }

        EdmUmailTemplateDetailResp resp = new EdmUmailTemplateDetailResp();
        BeanUtils.copyProperties(template, resp);
        return BaseResult.ofSuccess(resp);
    }
}
