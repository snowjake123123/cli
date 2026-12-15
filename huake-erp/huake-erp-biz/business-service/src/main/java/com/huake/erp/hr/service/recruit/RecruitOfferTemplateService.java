package com.huake.erp.hr.service.recruit;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.RecruitOfferTemplateMapper;
import com.huake.erp.hr.entity.recruit.RecruitOfferTemplate;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferTemplateSearchVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferTemplateRespVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * offer模板信息表(RecruitOfferTemplate)表实现类
 * @author rex
 * @since 2025-02-27
 */
@Service
public class RecruitOfferTemplateService extends ServiceImpl<RecruitOfferTemplateMapper, RecruitOfferTemplate> {

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    public BaseResult<RecruitOfferTemplateRespVo> getOfferTemplateById(Long templateId) {
        RecruitOfferTemplate edmMailTemplate = baseMapper.selectById(templateId);
        if (Objects.isNull(edmMailTemplate)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        RecruitOfferTemplateRespVo templateRespVo = BeanUtil.copyProperties(edmMailTemplate, RecruitOfferTemplateRespVo.class);
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(templateId), FileObjTypeEnum.RECRUIT_OFFER_TEMPLATE.getObjType());
        templateRespVo.setFileResp(fileResps);
        return BaseResult.ofSuccess(templateRespVo);
    }


    /**
     * 查询offer模板列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public List<RecruitOfferTemplate> getTemplateList(RecruitOfferTemplateSearchVo searchVo) {
        /*searchVo.setUserId(SecurityUtil.getUser().getUserId());*/
        return baseMapper.getTemplateList(searchVo);
    }

    /**
     * 新增offer模板
     *
     * @param param 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<RecruitOfferTemplate> insert(RecruitOfferTemplateRespVo param) {
        SecurityUserInfo user = SecurityUtil.getUser();
        RecruitOfferTemplate baseData = BeanUtil.copyProperties(param, RecruitOfferTemplate.class);
        baseData.setOrgId(user.getOrgId());
        baseData.setTemplateId(IdWorker.getId());
        baseData.setTenantId(user.getTenantId());
        baseMapper.insert(baseData);
        // 保存模板内容图片等信息
        sysFileService.updateFileRelated(param.getFileReq(), baseData.getTemplateId());
        return BaseResult.ofSuccess(baseData);
    }


    /**
     * 修改offer模板
     *
     * @param param 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<RecruitOfferTemplate> update(RecruitOfferTemplateRespVo param) {
        RecruitOfferTemplate edmMailTemplate = getById(param.getTemplateId());
        if (Objects.isNull(edmMailTemplate)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        BeanUtil.copyProperties(param, edmMailTemplate);
        //SecurityUserInfo user = SecurityUtil.getUser();
        baseMapper.updateById(edmMailTemplate);
        // 变更模板内容图片等信息
        sysFileService.updateFileRelated(param.getFileReq(), edmMailTemplate.getTemplateId());
        return BaseResult.ofSuccess(edmMailTemplate);
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<RecruitOfferTemplate> lqw = new LambdaUpdateWrapper<>();
        lqw.set(RecruitOfferTemplate::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), RecruitOfferTemplate::getTemplateId, idList);
        baseMapper.update(lqw);
        sysFileRelatedService.deleteFileRelatedByObjIds(idList);
        return BaseResult.ofSuccess();
    }


    /**
     * 分页查询offer模板
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<RecruitOfferTemplateRespVo>> getTemplatePage(RecruitOfferTemplateSearchVo searchVo) {
        Page<RecruitOfferTemplateRespVo> voPage = baseMapper.getTemplatePage(new Page<>(searchVo.getPageNum(), searchVo.getPageSize()), searchVo);
        return BaseResult.ofSuccess(voPage);
    }


}
