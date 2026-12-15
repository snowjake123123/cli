package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.api.dto.BizFileReqAndObjIdDto;
import com.huake.erp.file.api.feign.RemoteFileRelatedSearchService;
import com.huake.erp.file.api.feign.RemoteSysFileRelatedService;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.file.api.message.FileMessage;
import com.huake.erp.mail.dao.MailSignMapper;
import com.huake.erp.mail.entity.MailSign;
import com.huake.erp.mail.enums.MailSignVariableEnum;
import com.huake.erp.mail.enums.MailTemplateTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.sign.MailSignContentVo;
import com.huake.erp.mail.vo.sign.MailSignMigrateReqVo;
import com.huake.erp.mail.vo.sign.MailSignMigrateRespVo;
import com.huake.erp.mail.vo.sign.MailSignReqVo;
import com.huake.erp.mail.vo.sign.MailSignVariableVo;
import com.huake.erp.mail.vo.sign.MailSignVo;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.dto.BrandSignInfoDto;
import com.huake.erp.system.api.feign.RemoteSysBrandService;
import com.huake.erp.system.api.feign.RemoteSysParamSettingService;
import com.huake.erp.user.api.dto.UserSignContentDto;
import com.huake.erp.user.api.feign.RemoteUserSignContentService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮箱签名信息表(MailSign)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-16
 */
@Service
public class MailSignService extends ServiceImpl<MailSignMapper, MailSign> {


    @Resource
    private RemoteSysParamSettingService remoteSysParamSettingService;

    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private RemoteSysFileRelatedService remoteFileRelatedService;

    @Resource
    private RemoteFileRelatedSearchService remoteFileRelatedSearchService;

    @Resource
    private MailSignMapper mailSignMapper;

    @Resource
    private OutboxService outboxService;

    @Resource
    private RemoteUserSignContentService remoteUserSignContentService;

    @Resource
    private RemoteSysBrandService remoteSysBrandService;

    /**
     * 通过ID查询单条数据
     *
     * @param signId 主键
     * @return 实例对象
     */
    public BaseResult<MailSignVo> queryById(Long signId) {
        MailSignVo mailSign = checkAndGetMailSignById(signId);
        mailSign.setFileResp(remoteFileRelatedSearchService.getFullFileByObjId(signId).getData());
        return BaseResult.ofSuccess(mailSign);
    }

    private MailSignVo checkAndGetMailSignById(Long signId) {
        MailSignVo mailSignVo = this.mailSignMapper.queryById(signId);
        if (null == mailSignVo) {
            throw new ServiceException(MailErrorCode.MAIL_SIGN_NO_EXIST);
        }
        return mailSignVo;
    }

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailSignVo>> getPage(MailSignReqVo reqVo) {
        int pageNum = reqVo.getPageNum();
        int pageSize = reqVo.getPageSize();
        Page<MailSignVo> page = new Page<>(pageNum, pageSize);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(mailSignMapper.getPage(page, reqVo));
    }

    /**
     * 新增数据
     *
     * @param mailSignVo 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(MailSignVo mailSignVo) {
        if (MailTemplateTypeEnum.PERSON.getKey() == mailSignVo.getSignType()
                && mailSignVo.getAccountId() == null) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_NOT_NULL);
        }
        boolean signUnique = checkSignUnique(mailSignVo);
        if (Boolean.FALSE.equals(signUnique)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_SIGN_EXIST);
        }
        MailSign mailSign = BeanUtil.copyProperties(mailSignVo, MailSign.class);
        // 默认 非默认邮箱签名
        mailSign.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        mailSign.setOrgId(SecurityUtil.getUser().getOrgId());
        mailSign.setCreateTime(new Date());
        int insert = this.mailSignMapper.insert(mailSign);
        if (insert > 0) {
            BizFileReqAndObjIdDto bizFileReqAndObjIdDto = BizFileReqAndObjIdDto.builder()
                    .fileReq(mailSignVo.getFileReq()).objId(mailSign.getSignId())
                    .build();
            outboxService.sendMessage(bizFileReqAndObjIdDto, FileMessage.updateFileRelated());
//            remoteSysFileService.updateFileRelated(mailSignVo.getFileReq(), mailSign.getSignId());
        }
        return BaseResult.ofSuccess(insert);
    }


    /**
     * 修改数据
     *
     * @param mailSignVo 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(MailSignVo mailSignVo) {
        boolean signUnique = checkSignUnique(mailSignVo);
        if (Boolean.FALSE.equals(signUnique)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_SIGN_EXIST);
        }
        Long signId = mailSignVo.getSignId();
        MailSign mailSign = checkAndGetMailSignById(signId);
        BeanUtil.copyProperties(mailSignVo, mailSign);
        int update = this.mailSignMapper.updateById(mailSign);
        if (update > 0) {
            outboxService.sendMessage(mailSignVo.getFileReq(), FileMessage.updateFileRelatedSimple());
//            remoteSysFileService.updateFileRelatedSimple(mailSignVo.getFileReq());
        }
        return BaseResult.ofSuccess(update);
    }


    private boolean checkSignUnique(MailSignVo mailSignVo) {
        // 校验邮箱设置项是否存在
        LambdaQueryWrapper<MailSign> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailSign::getSignName, mailSignVo.getSignName());
        queryWrapper.eq(MailSign::getOrgId, SecurityUtil.getUser().getOrgId());
        queryWrapper.eq(MailSign::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        queryWrapper.eq(MailSign::getSignType, mailSignVo.getSignType());
        // 个人签名
        if (MailTemplateTypeEnum.PERSON.getKey() == mailSignVo.getSignType()) {
            queryWrapper.eq(MailSign::getAccountId, mailSignVo.getAccountId());
        }
        if (Objects.nonNull(mailSignVo.getSignId())) {
            queryWrapper.ne(MailSign::getSignId, mailSignVo.getSignId());
        }
        MailSign one = super.getOne(queryWrapper);
        return one == null;
    }


    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        int deleted = baseMapper.deleteBatchIds(ids);
        // 删除签名附件信息
        if (deleted > 0) {
//            remoteFileRelatedService.deleteFileRelatedByObjIds(ids);
            outboxService.sendMessage(ids, FileMessage.deleteFileRelatedByObjIds());
        }
        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 设置默认邮箱签名
     *
     * @param signId 主键
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    public BaseResult<Object> setDefault(Long signId) {
        MailSignVo signVo = queryById(signId).getData();
        if (NormalDeleteEnum.NORMAL.getKey() == signVo.getIsDefault()) {
            return BaseResult.ofSuccess();
        }
        baseMapper.updateDefaultSign(signId, SecurityUtil.getUser().getOrgId(), signVo.getSignType(), signVo.getAccountId());
        return BaseResult.ofSuccess();
    }


    /**
     * 邮件签名启用禁用
     *
     * @return int
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        Integer status = reqVo.getStatus();
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(status))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        LambdaUpdateWrapper<MailSign> lqw = new LambdaUpdateWrapper<>();
        lqw.set(MailSign::getSignStatus, reqVo.getStatus())
                .in(CollUtil.isNotEmpty(reqVo.getIdList()), MailSign::getSignId, reqVo.getIdList());
        return BaseResult.ofSuccess(baseMapper.update(null, lqw));
    }

    /**
     * 查询邮箱签名变量
     *
     * @return 签名变量
     */
    public BaseResult<List<MailSignVariableVo>> getVariableList() {
        List<MailSignVariableVo> list = new ArrayList<>();
        for (MailSignVariableEnum v : MailSignVariableEnum.values()) {
            list.add(new MailSignVariableVo(v.getVariableName(), v.getVariableField(), v.getVariableLang()));
        }
        return BaseResult.ofSuccess(list);
    }


    /**
     * 查询我可用的邮箱签名
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailSignVo>> getAvailableSign(MailSignReqVo reqVo) {
        int pageNum = reqVo.getPageNum();
        int pageSize = reqVo.getPageSize();
        List<MailSignVo> mailSigns = getAvaiableSignList(reqVo);
        return BaseResult.ofSuccess(PageUtil.getPage(mailSigns, pageNum, pageSize));
    }

    /**
     * 查询当前可用的邮箱签名列表 按照默认签名和签名修改时间排序
     *
     * @return 可用的邮箱签名列表
     */
    private List<MailSignVo> getAvaiableSignList(MailSignReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> deptIds = user.getDeptList().stream().map(CurrUserDeptRespVo::getDeptId).toList();
        List<Long> roleIds = user.getRoleList().stream().map(CurrUserRoleRespVo::getRoleId).toList();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setDeptIds(deptIds);
        reqVo.setRoleIds(roleIds);
        // 调用系统参数 查询是否开启公司邮件签名 公司签名开启后 只能选择公司签名
        String paramKey = SysParamKeyEnum.ORG_MAIL_SIGN.getParamKey();
        SysParamSetting paramValue = remoteSysParamSettingService.getParamValueByKeyAndOrg(paramKey, user.getOrgId()).getData();
        boolean orgMailSignIsOpen = Objects.nonNull(paramValue)
                && Boolean.TRUE.toString().equalsIgnoreCase(paramValue.getParamValue());
        // 公司签名开启后 只查询公司签名
        List<MailSignVo> mailSigns;
        if (orgMailSignIsOpen) {
            mailSigns = mailSignMapper.getOrgMailSignList(reqVo);
        } else {
            // 公司签名未开启时 再查询个人签名
            mailSigns = getSelfMailSign(reqVo);
        }
        return mailSigns;
    }


    private List<MailSignVo> getSelfMailSign(MailSignReqVo reqVo) {
        return mailSignMapper.getSelfMailSign(reqVo);
    }


    /**
     * 查询邮箱签名内容
     *
     * @param signId 签名id
     * @return 签名变量
     */
    public BaseResult<MailSignVo> getSignContent(Long accountId, Long signId) {
        MailSignVo mailSign = null;
        if (signId != null) {
            mailSign = checkAndGetMailSignById(signId);
        } else {
            MailSignReqVo reqVo = new MailSignReqVo();
            reqVo.setAccountId(accountId);
            List<MailSignVo> avaiableSignList = getAvaiableSignList(reqVo);
            if (CollUtil.isNotEmpty(avaiableSignList)) {
                mailSign = avaiableSignList.get(0);
            }
        }
        if (mailSign == null) {
            return BaseResult.ofSuccess();
        }
        // 查询变量内容 - 使用远程调用替换存储过程
        MailSignContentVo contentVo = getMailSignContent(SecurityUtil.getUser().getUserId(), mailSign.getBrandId());
        if (Objects.nonNull(contentVo)) {
            // 替换
            mailSign.setSignContent(contentVo.getContent(mailSign.getSignContent()));
            return BaseResult.ofSuccess(mailSign);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取邮件签名内容
     *
     * @param userId  用户ID
     * @param brandId 品牌ID
     * @return 邮件签名内容
     */
    private MailSignContentVo getMailSignContent(Long userId, Long brandId) {
        try {
            // 调用用户服务获取用户信息
            BaseResult<UserSignContentDto> userResult = remoteUserSignContentService.getUserSignContent(userId);
            UserSignContentDto userDto = userResult.getData();

            // 调用系统服务获取品牌信息

            BrandSignInfoDto brandDto = null;
            if (brandId != null) {
                BaseResult<BrandSignInfoDto> brandResult = remoteSysBrandService.getBrandInfo(brandId);
                brandDto = brandResult.getData();
            }

            if (userDto == null) {
                return null;
            }

            // 组装MailSignContentVo
            MailSignContentVo contentVo = new MailSignContentVo();

            // 用户信息
            contentVo.setUserNameCn(userDto.getUserNameCn());
            contentVo.setUserNameEn(userDto.getUserNameEn());
            contentVo.setUserPostCn(userDto.getUserPostCn());
            contentVo.setUserPostEn(userDto.getUserPostEn());
            contentVo.setPhoneNumber(userDto.getPhoneNumber());
            contentVo.setContactNumber(userDto.getContactNumber());
            contentVo.setWhatsapp(userDto.getWhatsapp());
            contentVo.setWechat(userDto.getWechat());
            contentVo.setSkype(userDto.getSkype());
            contentVo.setQq(userDto.getQq());
            contentVo.setFacebook(userDto.getFacebook());
            contentVo.setLinkedin(userDto.getLinkedin());
            contentVo.setTwitter(userDto.getTwitter());

            // 组织信息
            contentVo.setOrgName(userDto.getOrgName());
            contentVo.setOrgNameEn(userDto.getOrgNameEn());
            contentVo.setWebsite(userDto.getWebsite());
            contentVo.setAddressCn(userDto.getAddressCn());
            contentVo.setAddressEn(userDto.getAddressEn());
            contentVo.setPostCode(userDto.getPostCode());

            // 品牌信息
            if (brandDto != null) {
                contentVo.setBrandSite(brandDto.getBrandSite());
                contentVo.setBrandNameCn(brandDto.getBrandNameCn());
                contentVo.setBrandNameEn(brandDto.getBrandNameEn());
                contentVo.setBrandLogoId(brandDto.getBrandLogoId());
                contentVo.setTelephone(brandDto.getTelephone());
                contentVo.setBusinessAddress(brandDto.getBusinessAddress());
                contentVo.setBusinessAddressEn(brandDto.getBusinessAddressEn());
                contentVo.setBrandPostCode(brandDto.getBrandPostCode());
            }

            return contentVo;
        } catch (Exception e) {
            // 记录日志并返回null
            return null;
        }
    }

    /**
     * 根据账号ID物理删除签名
     *
     * @param accountId 账号ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAccountId(Long accountId) {
        // 先查询出ID，删除关联文件
        List<MailSign> signs = baseMapper.selectList(new LambdaQueryWrapper<MailSign>().eq(MailSign::getAccountId, accountId));
        if (CollUtil.isNotEmpty(signs)) {
            List<Long> ids = signs.stream().map(MailSign::getSignId).toList();
            deleteByIds(ids);
        }
    }

    /**
     * 迁移邮件签名
     *
     * @param reqVo 迁移参数
     * @return 迁移结果
     */
    @CacheEvict(cacheNames = {"mail:sign"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSignMigrateRespVo> migrate(MailSignMigrateReqVo reqVo) {
        MailSignMigrateRespVo respVo = new MailSignMigrateRespVo();
        Set<String> failSigns = new HashSet<>();
        int successCount = 0;
        int failCount = 0;

        // 查询目标账号已有的签名，用于校验重名
        LambdaQueryWrapper<MailSign> targetQuery = new LambdaQueryWrapper<>();
        targetQuery.eq(MailSign::getAccountId, reqVo.getTargetAccountId());
        targetQuery.eq(MailSign::getOrgId, SecurityUtil.getUser().getOrgId());
        targetQuery.eq(MailSign::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<MailSign> targetExistSigns = baseMapper.selectList(targetQuery);
        Set<String> existSignNames = targetExistSigns.stream().map(MailSign::getSignName).collect(Collectors.toSet());

        // 查询要迁移的源签名
        List<MailSign> sourceSigns = baseMapper.selectByIds(reqVo.getSignIds());

        Long userId = SecurityUtil.getUser().getOriginalUser().getUserId();
        Date currentTime = new Date();

        for (MailSign sign : sourceSigns) {
            // 校验重名
            if (existSignNames.contains(sign.getSignName())) {
                failSigns.add(sign.getSignName());
                failCount++;
                continue;
            }

            if (Boolean.TRUE.equals(reqVo.getIsKeep())) {
                // 复制签名
                copySign(reqVo, sign, userId, currentTime, existSignNames);
            } else {
                // 移动签名
                moveSign(reqVo, sign, userId, currentTime, existSignNames);
            }
            successCount++;
        }

        respVo.setSuccessCount(successCount);
        respVo.setFailCount(failCount);
        respVo.setFailSigns(failSigns);
        return BaseResult.ofSuccess(respVo);
    }

    private void moveSign(MailSignMigrateReqVo reqVo, MailSign sign, Long userId, Date currentTime, Set<String> existSignNames) {
        // 不保留原记录 (Move)
        LambdaUpdateWrapper<MailSign> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(MailSign::getAccountId, reqVo.getTargetAccountId())
                .set(MailSign::getIsDefault, NormalDeleteEnum.DELETED.getKey())
                .set(MailSign::getUpdateBy, userId)
                .set(MailSign::getUpdateTime, currentTime)
                .set(MailSign::getCreateBy, userId)
                .set(MailSign::getCreateTime, currentTime)
                .eq(MailSign::getSignId, sign.getSignId());
        baseMapper.update(null, updateWrapper);

        // 更新名字集合
        existSignNames.add(sign.getSignName());
    }

    private void copySign(MailSignMigrateReqVo reqVo, MailSign sign, Long userId, Date currentTime, Set<String> existSignNames) {
        // 保留原记录 (Copy)
        MailSignVo signVo = checkAndGetMailSignById(sign.getSignId());
        signVo.setFileResp(remoteFileRelatedSearchService.getFullFileByObjId(sign.getSignId()).getData());

        MailSign mailSign = new MailSign();
        BeanUtil.copyProperties(signVo, mailSign);
        mailSign.setSignId(null);
        mailSign.setAccountId(reqVo.getTargetAccountId());
        mailSign.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        mailSign.setCreateBy(userId);
        mailSign.setCreateTime(currentTime);
        mailSign.setUpdateBy(userId);
        mailSign.setUpdateTime(currentTime);

        this.mailSignMapper.insert(mailSign);

        // 处理附件关联
        if (CollUtil.isNotEmpty(signVo.getFileResp())) {
            BizFileReq fileReq = new BizFileReq().withAddFileIdList(
                    signVo.getFileResp().stream().map(BizFileResp::getFileId).toList()
            );
            BizFileReqAndObjIdDto bizFileDto = BizFileReqAndObjIdDto.builder()
                    .fileReq(fileReq).objId(mailSign.getSignId())
                    .build();
            outboxService.sendMessage(bizFileDto, FileMessage.updateFileRelated());
        }

        // insert 之后认为成功，更新已有的名字集合
        existSignNames.add(mailSign.getSignName());
    }

}

