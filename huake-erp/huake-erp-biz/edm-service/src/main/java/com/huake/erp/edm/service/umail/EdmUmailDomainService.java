package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailDomainMapper;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainStatusEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailDomainPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailDomainSaveReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailDomainDetailResp;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * UMail域名管理服务
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Service
public class EdmUmailDomainService extends ServiceImpl<EdmUmailDomainMapper, EdmUmailDomain> {

    /**
     * 正则表达式核心说明：
     * 1. ^[a-z0-9]：必须以小写字母或数字开头（破除首尾限制-开头）
     * 2. (?:[a-z0-9-]{0,61}[a-z0-9])?：中间标签，允许字母/数字/连字符，最长63，且不能以连字符结尾
     * 3. \\.[a-z]{2,}：顶级域名，必须以点开头，且最后一部分至少2个字母（破除点号规则）
     * 4. {1,63}$：最后一个标签长度1-63
     * 5. 整体非捕获组 (?:\\.[a-z0-9-]{1,63})+ 确保至少有两个点号分隔的标签（通用结构）
     */
    private static final String DOMAIN_REGEX = "^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)(?:\\.(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?))*\\.[a-z]{2,63}$";

    private static final Pattern DOMAIN_PATTERN = Pattern.compile(DOMAIN_REGEX);

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    public Page<EdmUmailDomain> getPage(EdmUmailDomainPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<EdmUmailDomain> edmUmailDomainPage = new Page<>(req.getPageNum(), req.getPageSize());
        // 查询列表
        return baseMapper.getPage(edmUmailDomainPage, req);
    }

    public BaseResult<EdmUmailDomainDetailResp> getDetail(Long id) {
        EdmUmailDomain domain = baseMapper.selectById(id);
        // 域名属于其它组织时按无数据处理
        if (Objects.isNull(domain) || !Objects.equals(domain.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_NOT_EXIST);
        }
        EdmUmailDomainDetailResp resp = new EdmUmailDomainDetailResp();
        BeanUtils.copyProperties(domain, resp);
        return BaseResult.ofSuccess(resp);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertDomain(EdmUmailDomainSaveReq req) {
        LambdaQueryWrapper<EdmUmailDomain> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(EdmUmailDomain::getDomain, req.getDomain());
        EdmUmailDomain existDomain = baseMapper.selectOne(existWrapper);
        if (Objects.nonNull(existDomain)) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_ALREADY_EXIST);
        }
        if (!isValid(req.getDomain())) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_FORMAT_IS_INVALID);
        }
        edmUmailApiClientService.domainAdd(req.getDomain());
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmUmailDomain domain = new EdmUmailDomain();
        domain.setDomain(req.getDomain());
        domain.setStatus(EdmUmailDomainStatusEnum.PENDING.getKey());
        domain.setOrgId(user.getOrgId());
        domain.setCreateBy(user.getUserId());
        Date now = new Date();
        domain.setCreateTime(now);
        domain.setUpdateBy(user.getUserId());
        domain.setUpdateTime(now);
        domain.setTenantId(user.getTenantId());
        baseMapper.insert(domain);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        List<EdmUmailDomain> domains = baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(domains)) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_NOT_EXIST);
        }

        for (EdmUmailDomain domain : domains) {
            // 验证通过的域名不能删除
            if (domain.getStatus().equals(EdmUmailDomainStatusEnum.VERIFIED.getKey())) {
                return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_VERIFIED);
            }
            // 调用UMail删除域名
            edmUmailApiClientService.domainDel(domain.getDomain());
            baseMapper.deleteById(domain.getId());
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> verify(Long id) {
        EdmUmailDomain domain = getDomainById(id);
        Integer status = domain.getStatus();
        JSONObject jsonObject = edmUmailApiClientService.domainCheck(domain.getDomain());
        if (jsonObject.containsKey("domain")) {
            JSONObject domainObject = (JSONObject) jsonObject.get("domain");
            Long domainUmailId = domainObject.getLong("domain_id");
            if (domainUmailId <= 0L) {
                return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_NOT_EXIST);
            }
            Integer umailStatus = domainObject.getInteger("status");
            if (umailStatus.equals(3)) {
                status = EdmUmailDomainStatusEnum.VERIFIED.getKey();
            } else {
                status = EdmUmailDomainStatusEnum.FAILED.getKey();
            }
        }
        domain.setStatus(status);
        domain.setUpdateTime(new Date());
        domain.setUpdateBy(SecurityUtil.getUser().getUserId());
        baseMapper.updateById(domain);
        return BaseResult.ofSuccess(status);
    }

    public BaseResult<String> setting(Long id) {
        EdmUmailDomain domain = getDomainById(id);
        if (StrUtil.isNotBlank(domain.getDkim())) {
            return BaseResult.ofSuccess(domain.getDkim());
        }
        String dkim = null;
        JSONObject jsonObject = edmUmailApiClientService.domainCheck(domain.getDomain());
        if (jsonObject.containsKey("domain")) {
            JSONObject domainObject = (JSONObject) jsonObject.get("domain");
            dkim = domainObject.getString("dkim");
        }
        if (StrUtil.isBlank(dkim)) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_SETTING_ERROR);
        }
        domain.setDkim(dkim);
        domain.setUpdateTime(new Date());
        domain.setUpdateBy(SecurityUtil.getUser().getUserId());
        baseMapper.updateById(domain);
        return BaseResult.ofSuccess(dkim);
    }

    public EdmUmailDomain getDomainById(Long id) {
        EdmUmailDomain domain = baseMapper.selectById(id);
        if (Objects.isNull(domain)) {
            throw new ServiceException(EdmUmailErrorCode.DOMAIN_NOT_EXIST);
        }
        return domain;
    }

    /**
     * 执行域名校验
     *
     * @param domain 待校验域名
     * @return 合法返回 true
     */
    public static boolean isValid(String domain) {
        if (StrUtil.isBlank(domain) || domain.length() > 253) {
            return false;
        }
        // 2. 正则匹配（覆盖字符、首尾、点号、标签长度规则）
        return DOMAIN_PATTERN.matcher(domain).matches();
    }

    public List<EdmUmailDomain> getList(EdmUmailDomainPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        return baseMapper.getPage(req);
    }
}
