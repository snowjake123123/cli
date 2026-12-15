package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailAccountMapper;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailAccount;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainStatusEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAccountPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAccountSaveReq;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * UMail账号管理服务
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Service
public class EdmUmailAccountService extends ServiceImpl<EdmUmailAccountMapper, EdmUmailAccount> {

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    @Resource
    private EdmUmailDomainService edmUmailDomainService;

    /**
     * 分页查询账号列表
     *
     * @param req 查询条件
     * @return 分页结果
     */
    public Page<EdmUmailAccount> getPage(EdmUmailAccountPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<EdmUmailAccount> edmUmailAccountPage = new Page<>(req.getPageNum(), req.getPageSize());
        return baseMapper.getPage(edmUmailAccountPage, req);
    }

    /**
     * 新增/编辑账号
     *
     * @param req 账号信息
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailAccount> insertAccount(EdmUmailAccountSaveReq req) {
        // 1. 校验域名是否存在且已验证
        EdmUmailDomain domain = edmUmailDomainService.getById(req.getDomainId());
        if (Objects.isNull(domain)) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_NOT_EXIST);
        }
        if (!domain.getStatus().equals(EdmUmailDomainStatusEnum.VERIFIED.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.DOMAIN_NOT_VERIFIED);
        }
        // 2. 校验账号是否已存在
        String fullAccount = req.getAccount() + "@" + domain.getDomain();
        LambdaQueryWrapper<EdmUmailAccount> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(EdmUmailAccount::getAccount, req.getAccount())
                .eq(EdmUmailAccount::getDomainId, req.getDomainId());
        EdmUmailAccount existAccount = baseMapper.selectOne(existWrapper);
        if (Objects.nonNull(existAccount)) {
            return BaseResult.ofFail(EdmUmailErrorCode.ACCOUNT_ALREADY_EXIST);
        }
        req.setPwd("jiuhuo123");
        // 3. 调用UMail API添加账号
        edmUmailApiClientService.mailboxAdd(fullAccount, req.getPwd());
        // 4. 保存到本地数据库
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmUmailAccount account = new EdmUmailAccount();
        account.setAccount(req.getAccount());
        account.setDomainId(req.getDomainId());
        account.setFullAccount(fullAccount);
        account.setPwd(req.getPwd());
        account.setStatus(1); // 默认启用
        account.setCreateBy(user.getUserId());
        account.setCreateTime(new Date());
        account.setOrgId(user.getOrgId());
        account.setTenantId(user.getTenantId());
        baseMapper.insert(account);
        return BaseResult.ofSuccess(account);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailAccount> updateAccount(EdmUmailAccountSaveReq req) {
        EdmUmailAccount account = baseMapper.selectById(req.getId());
        if (Objects.isNull(account)) {
            return BaseResult.ofFail(EdmUmailErrorCode.ACCOUNT_NOT_EXIST);
        }
        // 调用UMail API修改账号
        edmUmailApiClientService.mailboxEdit(account.getFullAccount(), account.getPwd(), req.getStatus());
        // 更新本地记录
        if (StrUtil.isNotBlank(req.getPwd())) {
            account.setPwd(req.getPwd());
        }
        account.setUpdateBy(SecurityUtil.getUser().getUserId());
        account.setUpdateTime(new Date());
        baseMapper.updateById(account);
        return BaseResult.ofSuccess(account);
    }

    /**
     * 删除账号
     *
     * @param idList 账号ID列表
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 查询账号信息
        List<EdmUmailAccount> accounts = baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(accounts)) {
            return BaseResult.ofFail(EdmUmailErrorCode.ACCOUNT_NOT_EXIST);
        }
        // 调用UMail API删除账号
        for (EdmUmailAccount account : accounts) {
            edmUmailApiClientService.mailboxDel(account.getFullAccount());
        }
        // 删除本地记录
        baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess();
    }

    public List<EdmUmailAccount> getList(EdmUmailAccountPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        return baseMapper.getPage(req);
    }
}
