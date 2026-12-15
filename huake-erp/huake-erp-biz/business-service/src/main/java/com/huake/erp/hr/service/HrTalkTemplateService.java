package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FuzzyMatcherUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.entity.HrTalkTemplate;
import com.huake.erp.hr.enums.HrTalkEnableStatusEnum;
import com.huake.erp.hr.enums.HrTalkSceneEnum;
import com.huake.erp.hr.dao.HrTalkRuleMapper;
import com.huake.erp.hr.dao.HrTalkTemplateMapper;
import com.huake.erp.hr.vo.req.HrTalkEnableReqVo;
import com.huake.erp.hr.vo.req.HrTalkTemplatePageReqVo;
import com.huake.erp.hr.vo.req.HrTalkTemplateUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkOutlineVo;
import com.huake.erp.hr.vo.resp.HrTalkTemplateDetailRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTemplatePageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 面谈模板 服务实现类（GGXM-2771 重构 4k：提纲 JSON 数组结构化 + 行内启停 + 被启用规则引用拦截）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkTemplateService extends ServiceImpl<HrTalkTemplateMapper, HrTalkTemplate> {

    @Resource
    private HrTalkTemplateMapper hrTalkTemplateMapper;

    @Resource
    private HrTalkRuleMapper hrTalkRuleMapper;

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 分页查询面谈模板（默认启用在前、禁用在后，再按更新时间倒序；提纲项数 SQL 计算列）
     *
     * @param reqVo 查询条件
     * @return 模板分页数据
     */
    public Page<HrTalkTemplatePageRespVo> page(HrTalkTemplatePageReqVo reqVo) {
        // 1. 组装当前用户与组织，搜索由 Mapper 处理
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        // 2. 数据库分页查询并转换枚举名
        Page<HrTalkTemplatePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrTalkTemplatePageRespVo> result = hrTalkTemplateMapper.page(page, reqVo);
        result.getRecords().forEach(this::fillEnumName);
        return result;
    }

    /**
     * 分页查询创建人漏斗候选（只跟随模板名称和创建时间，不跟启用状态及漏斗筛选联动）
     *
     * @param reqVo 列表查询条件
     * @return 创建人候选分页
     */
    public Page<DownListVo> funnelCreator(HrTalkTemplatePageReqVo reqVo) {
        HrTalkTemplatePageReqVo queryVo = buildFunnelQuery(reqVo);
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        Page<DownListVo> result = hrTalkTemplateMapper.funnelCreator(page, queryVo);
        fillSystemCreatorName(result);
        return result;
    }

    /**
     * 复制普通查询上下文，去掉漏斗筛选并判定系统创建搜索
     *
     * @param reqVo 原始列表查询条件
     * @return 不污染原始入参的漏斗查询条件
     */
    private HrTalkTemplatePageReqVo buildFunnelQuery(HrTalkTemplatePageReqVo reqVo) {
        HrTalkTemplatePageReqVo queryVo = new HrTalkTemplatePageReqVo();
        BeanUtils.copyProperties(reqVo, queryVo);
        queryVo.setScenes(null);
        queryVo.setEnableStatuses(null);
        queryVo.setEnableStatus(null);
        queryVo.setCreateBys(null);
        queryVo.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
        queryVo.setFuzzyQuerySystemCreate(StrUtil.isNotBlank(queryVo.getFunnelKeyword())
                && FuzzyMatcherUtil.isMatchIgnoreSpaces(queryVo.getFunnelKeyword(), systemCreator));
        return queryVo;
    }

    /**
     * 将系统创建哨兵转换为当前语言文案
     *
     * @param result 创建人候选分页
     */
    private void fillSystemCreatorName(Page<DownListVo> result) {
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        for (DownListVo candidate : result.getRecords()) {
            if (Objects.equals(candidate.getId(), CommonConstants.SYSTEM_BY)) {
                candidate.setValue(systemCreator);
            }
        }
    }

    /**
     * 查询面谈模板详情（从模板发起面谈/创建面谈时前端预填提纲依据，outlines 数组出参）
     *
     * @param id 模板id
     * @return 模板详情
     */
    public HrTalkTemplateDetailRespVo detail(Long id) {
        HrTalkTemplate template = requireExists(id);
        HrTalkTemplateDetailRespVo respVo = new HrTalkTemplateDetailRespVo();
        respVo.setId(template.getId());
        respVo.setTemplateName(template.getTemplateName());
        respVo.setScene(template.getScene());
        respVo.setOutlines(parseOutlines(template.getOutlines()));
        respVo.setEnableStatus(template.getEnableStatus());
        respVo.setCreateName(template.getCreateName());
        fillDetailEnumName(respVo);
        return respVo;
    }

    /**
     * 新增面谈模板（新增默认启用，名称不判重；提纲 JSON 数组落库）
     *
     * @param reqVo 模板信息
     * @return 影响行数
     */
    public Integer insert(HrTalkTemplateUpsertVo reqVo) {
        HrTalkPermissionUtil.check("hr:talk:task:template", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        // 1. 组装实体与公共冗余字段
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTemplate template = buildEntity(reqVo);
        template.setOrgId(simpleUser.getOrgId());
        template.setCreateName(simpleUser.getRealName());
        // 2. 保存（新增默认启用由入参控制，未传时置启用）
        if (template.getEnableStatus() == null) {
            template.setEnableStatus(HrTalkEnableStatusEnum.ENABLED.getVal());
        }
        boolean saved = this.save(template);
        log.info("新增面谈模板完成, id={}, name={}, result={}", template.getId(), template.getTemplateName(), saved);
        return saved ? 1 : 0;
    }

    /**
     * 修改面谈模板（模板变更不影响已建任务的提纲快照）
     *
     * @param reqVo 模板信息
     * @return 影响行数
     */
    public Integer update(HrTalkTemplateUpsertVo reqVo) {
        // 1. 与行内启停共用校验，避免编辑停用绕过启用规则引用限制。
        HrTalkPermissionUtil.check("hr:talk:task:template", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        HrTalkEnableReqVo enableReqVo = new HrTalkEnableReqVo();
        enableReqVo.setId(reqVo.getId());
        enableReqVo.setEnableStatus(reqVo.getEnableStatus());
        checkEnable(enableReqVo);
        // 2. 按id全量更新业务字段（BaseModel 公共字段由填充器处理，不手工维护）
        HrTalkTemplate template = buildEntity(reqVo);
        boolean updated = this.updateById(template);
        log.info("修改面谈模板完成, id={}, result={}", reqVo.getId(), updated);
        return updated ? 1 : 0;
    }

    /**
     * 面谈模板启停前置校验，与正式启停共用权限、组织及业务校验，不修改数据
     *
     * @param reqVo 目标启停状态
     * @return 校验通过返回true
     * @throws ServiceException 无操作权限、数据不存在或不允许启停时抛出
     */
    public Boolean checkEnable(HrTalkEnableReqVo reqVo) {
        log.debug("面谈模板启停前置校验, id={}, enableStatus={}", reqVo.getId(), reqVo.getEnableStatus());
        HrTalkPermissionUtil.check("hr:talk:task:template", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        if (HrTalkEnableStatusEnum.getByVal(reqVo.getEnableStatus()) == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTemplate template = requireExists(reqVo.getId());
        if (!Objects.equals(template.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_TEMPLATE_NOT_EXISTS);
        }
        // 只拦截停用，被启用规则引用的模板仍允许启用。
        if (HrTalkEnableStatusEnum.DISABLED.getVal().equals(reqVo.getEnableStatus())) {
            checkNotReferenced(List.of(reqVo.getId()), HrErrorCode.HR_TALK_TEMPLATE_REFERENCED_DISABLE);
        }
        log.debug("面谈模板启停前置校验通过, id={}", reqVo.getId());
        return Boolean.TRUE;
    }

    /**
     * 模板行内启停（被启用的自动生成规则引用的模板不可禁用，R-09 收紧）
     *
     * @param reqVo 启停请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer enable(HrTalkEnableReqVo reqVo) {
        // 1. 正式操作再次校验，避免确认期间权限或引用关系已变化
        checkEnable(reqVo);
        // 2. 更新目标启停状态
        HrTalkTemplate update = new HrTalkTemplate();
        update.setId(reqVo.getId());
        update.setEnableStatus(reqVo.getEnableStatus());
        this.updateById(update);
        log.info("面谈模板启停完成, id={}, enableStatus={}", reqVo.getId(), reqVo.getEnableStatus());
        return 1;
    }

    /**
     * 批量删除面谈模板（被启用的自动生成规则引用的模板不可删除，R-09 收紧；逻辑删除）
     *
     * @param ids 模板id集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer delete(List<Long> ids) {
        // 正式删除与预检共用整批校验，确认期间数据变化时仍会拦截。
        if (!checkDelete(ids)) {
            return 0;
        }
        boolean removed = this.removeByIds(ids);
        log.info("删除面谈模板完成, ids={}, result={}", ids, removed);
        return removed ? 1 : 0;
    }

    /**
     * 面谈模板删除前置校验，任一数据不存在、越组织或不允许删除时整批拦截
     *
     * @param ids 待删除的模板id集合
     * @return 非空集合全部可删除时返回true
     * @throws ServiceException 无操作权限、数据不存在或不允许删除时抛出
     */
    public Boolean checkDelete(List<Long> ids) {
        log.debug("面谈模板删除前置校验, ids={}", ids);
        HrTalkPermissionUtil.check("hr:talk:task:template", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        if (CollUtil.isEmpty(ids)) {
            return Boolean.FALSE;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        long existingCount = hrTalkTemplateMapper.selectCount(new LambdaQueryWrapper<HrTalkTemplate>()
                .in(HrTalkTemplate::getId, ids)
                .eq(HrTalkTemplate::getOrgId, simpleUser.getOrgId()));
        if (existingCount != ids.stream().distinct().count()) {
            throw new ServiceException(HrErrorCode.HR_TALK_TEMPLATE_NOT_EXISTS);
        }
        checkNotReferenced(ids, HrErrorCode.HR_TALK_TEMPLATE_REFERENCED_DELETE);
        log.debug("面谈模板删除前置校验通过, count={}", ids.size());
        return Boolean.TRUE;
    }

    /**
     * 校验模板未被启用的自动生成规则引用（被引用须先调整模板引用或停用规则）
     *
     * @param templateIds 待校验的模板id集合
     * @param errorCode 引用冲突错误码
     */
    private void checkNotReferenced(List<Long> templateIds, ErrorCodeModel errorCode) {
        Long referenced = hrTalkRuleMapper.selectCount(new LambdaQueryWrapper<HrTalkRule>()
                .in(HrTalkRule::getTemplateId, templateIds)
                .eq(HrTalkRule::getEnableStatus, HrTalkEnableStatusEnum.ENABLED.getVal()));
        if (referenced != null && referenced > 0) {
            throw new ServiceException(errorCode);
        }
    }

    /**
     * 校验模板存在且未删除
     *
     * @param id 模板id
     * @return 模板实体
     */
    private HrTalkTemplate requireExists(Long id) {
        HrTalkTemplate template = this.getById(id);
        if (template == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_TEMPLATE_NOT_EXISTS);
        }
        return template;
    }

    /**
     * 请求转实体（提纲数组序列化为 JSON 落库，B9）
     */
    private HrTalkTemplate buildEntity(HrTalkTemplateUpsertVo reqVo) {
        HrTalkTemplate template = new HrTalkTemplate();
        template.setId(reqVo.getId());
        template.setTemplateName(reqVo.getTemplateName());
        template.setScene(reqVo.getScene());
        template.setOutlines(JSON.toJSONString(reqVo.getOutlines()));
        template.setEnableStatus(reqVo.getEnableStatus());
        return template;
    }

    /**
     * 提纲 JSON 反序列化（容错：格式异常按空集合）
     */
    private List<HrTalkOutlineVo> parseOutlines(String outlines) {
        if (StringUtils.isBlank(outlines)) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(outlines).toJavaList(HrTalkOutlineVo.class);
        } catch (Exception e) {
            log.warn("模板提纲JSON解析失败, 按空处理, raw={}", outlines, e);
            return new ArrayList<>();
        }
    }

    /**
     * 填充分页行的枚举名
     */
    private void fillEnumName(HrTalkTemplatePageRespVo respVo) {
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(respVo.getScene());
        respVo.setSceneName(scene != null ? scene.getDesc() : null);
        HrTalkEnableStatusEnum status = HrTalkEnableStatusEnum.getByVal(respVo.getEnableStatus());
        respVo.setEnableStatusName(status != null ? status.getDesc() : null);
    }

    /**
     * 填充详情的枚举名
     */
    private void fillDetailEnumName(HrTalkTemplateDetailRespVo respVo) {
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(respVo.getScene());
        respVo.setSceneName(scene != null ? scene.getDesc() : null);
        HrTalkEnableStatusEnum status = HrTalkEnableStatusEnum.getByVal(respVo.getEnableStatus());
        respVo.setEnableStatusName(status != null ? status.getDesc() : null);
    }
}
