package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpCategoryCorrelationMapper;
import com.huake.erp.bp.dao.BpChargeUserMapper;
import com.huake.erp.bp.dao.BpSupplierArchivesBaseMapper;
import com.huake.erp.bp.dao.BpSupplierArchivesDetailsMapper;
import com.huake.erp.bp.dao.BpSupplierIndustryMapper;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.entity.BpSupplierIndustry;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpBatchEditReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesBaseVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesDetailsVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesUsedBySkuReqVo;
import com.huake.erp.bp.vo.req.BpSupplierEditDataVo;
import com.huake.erp.bp.vo.req.BpSupplierInfoReqVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesVo;
import com.huake.erp.bp.vo.resp.BpCategoryCorrelationRespVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesAllListVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpSupplierIndustryRespVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.vo.req.inq.InqSupplierInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.business.vo.resp.inq.InqSupplierInquiryRecordVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveBatchRecoverUpsertVo;
import com.huake.erp.common.vo.ArchiveDelVo;
import com.huake.erp.common.vo.ArchiveOperateContext;
import com.huake.erp.common.vo.ArchiveUpsertVo;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.follower.service.FollowerPermissionService;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static cn.hutool.core.util.ObjectUtil.isNotNull;
import static cn.hutool.core.util.ObjectUtil.isNull;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.SUPPLIER_ATTACHMENT, FileObjTypeEnum.SUPPLIER_FOLLOW_UP_ATTACHMENT,
        FileObjTypeEnum.SUPPLIER_CONTACT_RECORD_MAIN_BODY, FileObjTypeEnum.SUPPLIER_CERTIFICATION})
public class BpSupplierArchivesService extends ServiceImpl<BpSupplierArchivesBaseMapper, BpSupplierArchivesBase> implements IFileObjService {

    @Resource
    private BpSupplierArchivesBaseMapper supplierArchivesBaseMapper;
    @Resource
    private BpSupplierArchivesDetailsMapper supplierArchivesDetailsMapper;
    @Resource
    private BpChargeUserMapper chargeUserMapper;
    @Resource
    private BpSupplierIndustryMapper supplierIndustryMapper;
    @Resource
    private BpCategoryCorrelationMapper categoryCorrelationMapper;
    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private BpCategoryCorrelationService categoryCorrelationService;
    @Resource
    private BpSupplierIndustryService supplierIndustryService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BpCommonService commonService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    /**
     * 文件上传服务
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    /**
     * 联系人服务
     */
    @Resource
    private SysContactService contactService;
    /**
     * 银行账户服务
     */
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private BpContactRecordService bpContactRecordService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BpArchiveCompletionRateService completionRateService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;

    /**
     * 新增供货商档案信息
     *
     * @param infoVo 供货商档案信息实体类
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BusinessPartnerInsertRespVo> save(BpSupplierArchivesInfoVo infoVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 供货商档案基础信息
        BpSupplierArchivesBaseVo baseVo = infoVo.getSupplierArchivesBaseVo();
        // 供货商档案详细信息
        BpSupplierArchivesDetailsVo detailsVo = infoVo.getSupplierArchivesDetailsVo();
        // 校验参数
        verifyParam(baseVo.getSupplierName(), detailsVo.getCertificatesNo());
        // 持久化档案基础信息 生成档案id
        BpSupplierArchivesBase archivesBase = insertBaseInfo(baseVo, user);
        // 持久化数据(详细信息)
        BpSupplierArchivesDetails archivesDetails = insertDetailsInfo(detailsVo, archivesBase.getSupplierId());
        // 分管人和分类关联信息处理
        chargeUserAndCategoryHandle(baseVo, archivesBase);
        // 持久化主营行业信息
        if (CollUtil.isNotEmpty(detailsVo.getIndustryIds())) {
            supplierIndustryService.insertBatch(detailsVo.getIndustryIds(), archivesBase.getSupplierId());
        }
        // 持久化联系人信息
        commonService.contactAndBankVerify(infoVo.getBankAccountVo());
        contactAndBankHandle(infoVo, archivesBase);
        // 响应结果
        BusinessPartnerInsertRespVo insertRespResult = new BusinessPartnerInsertRespVo();
        insertRespResult.setBpId(archivesBase.getSupplierId());
        insertRespResult.setBpCode(archivesBase.getSupplierCode());
        // 计算并设置档案完善率
        setPerfectionRate(archivesBase, archivesDetails, user);

        return BaseResult.ofSuccess(insertRespResult);
    }

    private void setPerfectionRate(BpSupplierArchivesBase archivesBase,
                                   BpSupplierArchivesDetails archivesDetails,
                                   SecurityUserInfo user) {
        threadPoolTaskExecutor.execute(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                Integer total = NumberConstants.INTEGER_ZERO;
                Integer baseNumber = completionRateService.getBaseNumber(archivesBase);
                Integer detailNumber = completionRateService.getDetailNumber(archivesDetails);
                // 查询是否添加了主营行业
                Long industryCount = supplierIndustryMapper.selectCount(new LambdaQueryWrapper<BpSupplierIndustry>()
                        .eq(BpSupplierIndustry::getSupplierId, archivesBase.getSupplierId()));
                total = total + baseNumber + detailNumber;
                if (industryCount > 0) {
                    total++;
                }

                // 查询是否添加了联系人
                long contactCount = contactService.count(new LambdaQueryWrapper<SysContact>()
                        .eq(SysContact::getModuleId, archivesBase.getSupplierId()));
                if (contactCount > 0) {
                    total++;
                }
                // 查询是否添加了银行账户
                long bankCount = bankAccountService.count(new LambdaQueryWrapper<SysBankAccount>()
                        .eq(SysBankAccount::getModuleId, archivesBase.getSupplierId()));
                if (bankCount > 0) {
                    total++;
                }
                String completionRate = completionRateService.getCompletionRate(total);
                update(new LambdaUpdateWrapper<BpSupplierArchivesBase>()
                        .set(BpSupplierArchivesBase::getPerfectionRate, completionRate)
                        .eq(BpSupplierArchivesBase::getSupplierId, archivesBase.getSupplierId())
                        .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId()));
            } catch (Exception e) {
                log.error(">>> 供货商设置完善率异常！");
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
    }

    private void chargeUserAndCategoryHandle(@NotNull BpSupplierArchivesBaseVo supplierArchivesBaseVo,
                                             @NotNull BpSupplierArchivesBase archivesBase) {
        // 持久化分管人关联信息
        chargeUserService.insertChargeUser(supplierArchivesBaseVo.getChargeUserIds(),
                archivesBase.getSupplierId(),
                BusinessPartnerEnum.SUPPLIER.getValue());

        // 持久化供货商分类关联信息
        categoryCorrelationService.insertBatch(supplierArchivesBaseVo.getCategoryIds(),
                archivesBase.getSupplierId(),
                BusinessPartnerEnum.SUPPLIER.getValue());
    }

    /**
     * 持久化供货商详细信息
     *
     * @param supplierArchivesDetailsVo 供货商档案详细信息
     * @param supplierId                供货商id
     */
    private BpSupplierArchivesDetails insertDetailsInfo(BpSupplierArchivesDetailsVo supplierArchivesDetailsVo, Long supplierId) {
        BpSupplierArchivesDetails archivesDetails = new BpSupplierArchivesDetails();
        BeanUtils.copyProperties(supplierArchivesDetailsVo, archivesDetails);
        archivesDetails.setSupplierId(supplierId);
        archivesDetails.setOrgId(SecurityUtil.getUser().getOrgId());
        supplierArchivesDetailsMapper.insert(archivesDetails);
        return archivesDetails;
    }

    /**
     * 持久化供货商基本信息
     *
     * @param supplierArchivesBaseVo 供货商基本信息
     * @return 供货商基本信息
     */
    @NotNull
    private BpSupplierArchivesBase insertBaseInfo(BpSupplierArchivesBaseVo supplierArchivesBaseVo,
                                                  SecurityUserInfo user) {
        BpSupplierArchivesBase archivesBase = new BpSupplierArchivesBase();
        BeanUtils.copyProperties(supplierArchivesBaseVo, archivesBase);
        archivesBase.setSupplierId(IdWorker.getId());
        archivesBase.setCreateName(user.getRealName());
        archivesBase.setOrgId(user.getOrgId());
        archivesBase.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SUPPLIERS, BizSourceBillTypeEnum.SUPPLIER,
                archivesBase.getSupplierId(), archivesBase.getSupplierCode(), user.getOrgId(), user.getTenantId());
        archivesBase.setSupplierCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        supplierArchivesBaseMapper.insert(archivesBase);
        return archivesBase;
    }

    /**
     * 校验参数
     *
     * @param supplierName   供货商名称
     * @param certificatesNo 社会统一信用码
     */
    private void verifyParam(String supplierName, String certificatesNo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验同名供货商
        long countName = count(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .eq(BpSupplierArchivesBase::getSupplierName, supplierName)
                .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId()));
        if (countName > 0) {
            throw new ServiceException(BpErrorCode.BP_SUPPLIER_ARCHIVES_NAME_EXIST);
        }
        // 校验统一社会信用代码
        if (CharSequenceUtil.isBlank(certificatesNo)) {
            return;
        }
        long countCertificatesNo = supplierArchivesDetailsMapper.selectCount(
                new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                        .eq(BpSupplierArchivesDetails::getCertificatesNo, certificatesNo)
                        .eq(BpSupplierArchivesDetails::getOrgId, user.getOrgId()));
        if (countCertificatesNo > 0) {
            throw new ServiceException(BpErrorCode.BP_ARCHIVES_CERTIFICATES_NO_EXIST);
        }
    }

    /**
     * 删除供货商档案信息(进入回收站)
     *
     * @param ids 供货商档案id
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> remove(List<Long> ids) {
        // 校验参数
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 判断供货商是否被其他单据引用切
        Long count = supplierArchivesBaseMapper.verifyReferenced(ids);
        if (!NumberConstants.LONG_ZERO.equals(count)) {
            return BaseResult.ofFail(BpErrorCode.BP_HAVE_BEEN_CITED);
        }

        // 删除档案信息（加入回收站）
        update(new LambdaUpdateWrapper<BpSupplierArchivesBase>()
                .set(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal())
                .in(BpSupplierArchivesBase::getSupplierId, ids));

        // 删除档案详细信息
        applicationEventPublisher.publishEvent(new ArchiveDelVo(ids, BizSourceBillTypeEnum.SUPPLIER));
        return BaseResult.ofSuccess();
    }


    /**
     * 更新档案基础信息
     *
     * @param supplierId     档案id
     * @param archivesBaseVo 修改参数接收对象
     * @param objType        关联类型
     */
    public void editArchivesBase(Long supplierId, BpSupplierArchivesBaseVo archivesBaseVo, Integer objType) {
        // 查询现有的分管人
        LambdaQueryWrapper<BpChargeUser> queryWrapper = new LambdaQueryWrapper<BpChargeUser>().eq(BpChargeUser::getObjType, objType).eq(BpChargeUser::getObjId, supplierId);
        List<BpChargeUser> bpChargeUsers = chargeUserMapper.selectList(queryWrapper);
        List<Long> dbChargeUserIds = bpChargeUsers.stream().map(BpChargeUser::getUserId).toList();
        Set<Long> subtract = new HashSet<>(CollUtil.subtractToList(dbChargeUserIds, archivesBaseVo.getChargeUserIds()));
        // 客户分管人被剔除后 删除该供货商分管人的线索邮件
        if (CollUtil.isNotEmpty(subtract)) {
            Map<Long, Set<Long>> removeCustomerUserIdMap = new HashMap<>();
            removeCustomerUserIdMap.put(supplierId, subtract);
            crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);
        }
        // 更新分管人信息(删除现有关联)
        chargeUserMapper.delete(queryWrapper);
        // 更新分管人信息(添加新增关联)
        chargeUserService.insertChargeUser(archivesBaseVo.getChargeUserIds(), supplierId, objType);
        // 更新供货商关联分类信息(删除现有关联)
        categoryCorrelationMapper.delete(new LambdaQueryWrapper<BpCategoryCorrelation>()
                .eq(BpCategoryCorrelation::getObjType, objType)
                .eq(BpCategoryCorrelation::getObjId, supplierId));
        // 更新供货商关联分类信息(添加新增关联)
        categoryCorrelationService.insertBatch(archivesBaseVo.getCategoryIds(), supplierId, objType);
    }

    /**
     * 更新档案详细信息
     *
     * @param supplierId        档案id
     * @param archivesDetailsVo 修改参数接收对象
     */
    private void editArchivesDetails(Long supplierId,
                                     BpSupplierArchivesDetailsVo archivesDetailsVo,
                                     BpSupplierArchivesDetails archivesDetails) {
        // 更新供货商关联主营单位信息(删除现有关联信息)
        supplierIndustryMapper.delete(new LambdaQueryWrapper<BpSupplierIndustry>()
                .eq(BpSupplierIndustry::getSupplierId, supplierId));
        // 更新供货商关联主营单位信息(添加新增关联信息)
        if (CollUtil.isNotEmpty(archivesDetailsVo.getIndustryIds())) {
            List<Long> industryIds = archivesDetailsVo.getIndustryIds();
            supplierIndustryService.insertBatch(industryIds, supplierId);
        }
        // 更新供货商档案详细信息
        BeanUtils.copyProperties(archivesDetailsVo, archivesDetails);
        archivesDetails.setDetailsId(null);
        archivesDetails.setSupplierId(supplierId);
        //判断countryId,province_id,cityId是否为空,如果cityId为空将countryName,provinceName,cityName也置为空
        if (Objects.isNull(archivesDetails.getCityId())) {
            archivesDetails.setCityName(null);
        }
        if (Objects.isNull(archivesDetails.getCountryId())) {
            archivesDetails.setCountryName(null);
        }
        if (Objects.isNull(archivesDetails.getProvinceId())) {
            archivesDetails.setProvinceName(null);
        }
        supplierArchivesDetailsMapper.update(archivesDetails, new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                .eq(BpSupplierArchivesDetails::getSupplierId, supplierId));
    }


    /**
     * 查询全部供货商列表
     *
     * @param supplierArchivesReqVo 查询参数对象
     * @return 所有供货商列表
     */
    public BaseResult<List<BpSupplierArchivesListPageVo>> findAll(BpSupplierArchivesReqVo supplierArchivesReqVo) {
        if (Objects.equals(supplierArchivesReqVo.getSupplierType(), SupplierTypeEnum.PURCHASE.getType())) {
            // 获取所选节点下子节点id
            List<Long> childrenId = categoryService
                    .getChildrenId(supplierArchivesReqVo.getCategoryId(), BusinessPartnerEnum.SUPPLIER.getValue());
            // 根据节点id查询节点下所有供货商id
            List<Long> supplierIds = supplierArchivesBaseMapper.listSupplierIdByCategoryId(childrenId);
            supplierArchivesReqVo.setSupplierIds(supplierIds);
        }
        // 获取子节点下所有的档案数据
        supplierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpSupplierArchivesListPageVo> archivesAll = supplierArchivesBaseMapper.findList(supplierArchivesReqVo);
        return BaseResult.ofSuccess(archivesAll);
    }

    /**
     * 修改供货商档案信息
     *
     * @param infoVo 修改参数实体类
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = BpSupplierEditDataVo.class,
            tablePreFix = TablePreFixEnum.BP, keyPreFix = RedisCachePreFixEnum.BP,
            beanClass = BpEditDataBuildService.class, method = "getSupplierEditData")
    public BaseResult<Object> edit(Long supplierId, BpSupplierEditDataVo bpSupplierEditDataVo,
                                   BpSupplierArchivesInfoVo infoVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验参数
        BpSupplierArchivesBase archivesBase = getOne(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .eq(BpSupplierArchivesBase::getSupplierId, supplierId)
                .ne(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        if (isNull(archivesBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        // 修改供货商档案基本信息
        if (isNotNull(infoVo.getSupplierArchivesBaseVo())) {
            BpSupplierArchivesBaseVo archivesBaseVo = infoVo.getSupplierArchivesBaseVo();
            // 供货商名称判重(包括回收站里)
            long countName = count(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                    .eq(BpSupplierArchivesBase::getSupplierName, archivesBaseVo.getSupplierName())
                    .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId())
                    .ne(BpSupplierArchivesBase::getSupplierId, supplierId));
            if (countName > 0) {
                return BaseResult.ofFail(BpErrorCode.BP_SUPPLIER_ARCHIVES_NAME_EXIST);
            }
            editArchivesBase(supplierId, archivesBaseVo, BusinessPartnerEnum.SUPPLIER.getValue());
            // 更新供货商档案基础信息
            BeanUtils.copyProperties(archivesBaseVo, archivesBase);
            archivesBase.setSupplierId(supplierId);
            archivesBase.setSupplierCode(null);
            supplierArchivesBaseMapper.updateById(archivesBase);
        }

        // 修改供货商详细档案信息
        BpSupplierArchivesDetails archivesDetails = new BpSupplierArchivesDetails();
        if (isNotNull(infoVo.getSupplierArchivesDetailsVo())) {
            BpSupplierArchivesDetailsVo archivesDetailsVo = infoVo.getSupplierArchivesDetailsVo();
            editArchivesDetails(supplierId, archivesDetailsVo, archivesDetails);
        }
        commonService.contactAndBankVerify(infoVo.getBankAccountVo());
        contactAndBankHandle(infoVo, archivesBase);
        // 计算并设置完善率
        setPerfectionRate(archivesBase, archivesDetails, SecurityUtil.getUser());
        // 更新产品sku信息表中的供货商名称
        pdInfoSkuService.updateBatchSupplierNameBySupplierId(supplierId, archivesBase.getSupplierName());
        return BaseResult.ofSuccess(bpSupplierEditDataVo);
    }

    /**
     * 联系人银行信息处理
     *
     * @param supplierArchivesInfoVo 供货商档案信息入参
     * @param archivesBase           供货商档案信息
     */
    private void contactAndBankHandle(@NotNull BpSupplierArchivesInfoVo supplierArchivesInfoVo,
                                      @NotNull BpSupplierArchivesBase archivesBase) {
        // 修改联系人
        contactService.updateBatch(archivesBase.getSupplierId(), ModuleConstants.BP,
                supplierArchivesInfoVo.getSysContactVo());
        // 修改银行信息
        bankAccountService.updateBatch(archivesBase.getSupplierId(), supplierArchivesInfoVo.getBankAccountVo());

        // 存储档案和whatsapp的关联关系
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        applicationEventPublisher.publishEvent(new ArchiveUpsertVo(archivesBase.getSupplierId(), BizSourceBillTypeEnum.SUPPLIER,
                OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));
    }

    /**
     * 分页查询供货商列表
     *
     * @param reqVo 查询参数对象
     * @return 供货商列表
     */
    @Cacheable(cacheNames = "bp:supplier", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findList(@NotNull BpSupplierArchivesReqVo reqVo) {
        Page<BpSupplierArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(reqVo, user);
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        List<Long> followerIdList = reqVo.getFollowerIdList();
        if (CollUtil.isNotEmpty(followerIdList) && followerIdList.contains(null)) {
            reqVo.setFollowerIdList(followerIdList.stream().filter(Objects::nonNull).collect(Collectors.toList()));
            reqVo.setFollowerIdIsNull(true);
        }
        Page<BpSupplierArchivesListPageVo> archivesList = supplierArchivesBaseMapper.findList(page, reqVo);
        // 处理分类名称与分管人名称
        List<BpSupplierArchivesListPageVo> records = archivesList.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 分类名称和分管人名称的聚合操作
            List<Long> supplierIds = records.stream().map(BpSupplierArchivesListPageVo::getSupplierId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(supplierIds);
            for (BpSupplierArchivesListPageVo record : records) {
                if (CollUtil.isNotEmpty(joinedMap)) {
                    BpJointNameExtRespVo e = joinedMap.get(record.getSupplierId());
                    if (ObjectUtil.isNotNull(e)) {
                        record.setCategoryName(e.getCategoryNames());
                        record.setChargeUserName(e.getChargeUserNames());
                    }
                }
            }
        }
        return BaseResult.ofSuccess(archivesList);
    }

    //    @Cacheable(cacheNames = "bp:supplier:sku", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findListUsedBySku(BpSupplierArchivesUsedBySkuReqVo reqVo) {
        Page<BpSupplierArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        Page<BpSupplierArchivesListPageVo> archivesList = supplierArchivesBaseMapper.findListUsedBySku(page, reqVo);
        return BaseResult.ofSuccess(archivesList);
    }

    /**
     * 根据id查询供货商信息
     *
     * @param id 供货商id
     * @return 供货商信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BpSupplierArchivesExtRespVo> getById(Long id) {
        BpSupplierArchivesBase archivesBase = baseMapper.selectById(id);
        // 档案属于其它组织时按无数据处理，避免用其它组织的id查看档案
        if (isNull(archivesBase) || !Objects.equals(archivesBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }

        // 设置供货商档案基础信息
        BpSupplierArchivesExtRespVo supplierArchivesExtRespVo = new BpSupplierArchivesExtRespVo();
        BeanUtils.copyProperties(archivesBase, supplierArchivesExtRespVo);
        // 查询供货商分管人
        List<BpChargeUserRespVo> chargeUserRespVoList =
                chargeUserMapper.findByObjId(id, BusinessPartnerEnum.SUPPLIER.getValue());
        supplierArchivesExtRespVo.setChargeUserList(chargeUserRespVoList);
        // 查询供货商分类
        List<BpCategoryCorrelationRespVo> categoryCorrelationList =
                categoryCorrelationMapper.findByObjId(id, BusinessPartnerEnum.SUPPLIER.getValue());
        supplierArchivesExtRespVo.setCategoryList(categoryCorrelationList);
        // 查询供货商主营行业
        List<BpSupplierIndustryRespVo> industryList = supplierIndustryService.findBySupplierId(id);
        supplierArchivesExtRespVo.setSupplierIndustryList(industryList);
        // 获取供货商档案详细信息
        BpSupplierArchivesDetails archivesDetails = supplierArchivesDetailsMapper
                .selectOne(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                        .eq(BpSupplierArchivesDetails::getSupplierId, id));
        supplierArchivesExtRespVo.setBpSupplierArchivesDetails(archivesDetails);
        // 获取附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        if (CollUtil.isNotEmpty(fileRespList)) {
            List<BizFileResp> certificationFileResps = fileRespList.stream()
                    .filter(i -> FileBizTypeEnum.SUPPLIER_CERTIFICATION.getBizType().equals(i.getBizType())).toList();
            supplierArchivesExtRespVo.setCertificationFileResps(certificationFileResps);
            List<BizFileResp> attachmentFileResps = fileRespList.stream()
                    .filter(i -> FileBizTypeEnum.SUPPLIER_ATTACHMENT.getBizType().equals(i.getBizType())).toList();
            supplierArchivesExtRespVo.setAttachmentFileResps(attachmentFileResps);
        }
        // 根据字典表获取字典值
        Integer paymentClause = Objects.isNull(archivesDetails) ? null : archivesDetails.getPaymentClause();
        getDictData(supplierArchivesExtRespVo, archivesBase, paymentClause);
        return BaseResult.ofSuccess(supplierArchivesExtRespVo);
    }

    /**
     * 根据字典表获取字典值
     */
    private void getDictData(BpSupplierArchivesExtRespVo archivesExtRespVo,
                             BpSupplierArchivesBase archivesBase,
                             Integer paymentClause) {
        // 企业类型
        Map<String, String> companyMap = DictUtils.selectDictByType(DictDataEnum.SYS_COMPANY_TYPE.getDictType());
        archivesExtRespVo
                .setCompanyTypeName(companyMap
                        .getOrDefault(String.valueOf(archivesBase.getCompanyType()), StringUtils.EMPTY));
        // 经营类型
        Map<String, String> operateMap = DictUtils.selectDictByType(DictDataEnum.SYS_OPERATE_TYPE.getDictType());
        archivesExtRespVo
                .setOperateTypeName(operateMap.getOrDefault(String.valueOf(archivesBase.getOperateType()),
                        StringUtils.EMPTY));
        // 纳税人资质
        Map<String, String> taxpayerCertificationMap = DictUtils
                .selectDictByType(DictDataEnum.SYS_TAXPAYER_CERTIFICATION_TYPE.getDictType());
        archivesExtRespVo.setTaxpayerCertificationName(taxpayerCertificationMap
                .getOrDefault(String.valueOf(archivesBase.getTaxpayerCertification()), StringUtils.EMPTY));
        // 人员规模
        Map<String, String> staffSizeMap = DictUtils.selectDictByType(DictDataEnum.SYS_STAFF_SIZE.getDictType());
        archivesExtRespVo.setStaffSizeStr(staffSizeMap
                .getOrDefault(String.valueOf(archivesBase.getStaffSize()), StringUtils.EMPTY));
        // 付款条件
        Map<String, String> paymentTermsMap = DictUtils
                .selectDictByType(DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        archivesExtRespVo.setPaymentTerms(paymentTermsMap
                .getOrDefault(String.valueOf(paymentClause), StringUtils.EMPTY));
    }

    /**
     * @param supplierIds 供货商id集合
     * @return 供货商详细信息
     */
    public List<BpSupplierArchivesDetails> selectDetailsBySupplierIds(List<Long> supplierIds) {
        return supplierArchivesDetailsMapper.selectList(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                .in(BpSupplierArchivesDetails::getSupplierId, supplierIds));
    }

    /**
     * 批量修改分管人
     *
     * @param reqVo 修改参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public void editChargeUser(List<Long> objIds, BpBatchEditReqVo reqVo, Long orgId) {
        chargeUserMapper.removeBatchIds(BusinessPartnerEnum.SUPPLIER.getValue(), objIds);
        // 重新设置所选供货商的分管人
        List<BpChargeUser> chargeUserList = new LinkedList<>();
        List<Long> chargeUserIds = reqVo.getChargeUserIds();
        objIds.forEach(i -> chargeUserIds.forEach(e -> {
            BpChargeUser chargeUser = new BpChargeUser();
            chargeUser.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
            chargeUser.setObjId(i);
            chargeUser.setUserId(e);
            chargeUser.setOrgId(orgId);
            chargeUserList.add(chargeUser);
        }));
        chargeUserService.saveBatch(chargeUserList);
    }

    /**
     * 批量修改分类
     *
     * @param reqVo 修改参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public void editCategory(List<Long> objIds, BpBatchEditReqVo reqVo) {
        categoryCorrelationMapper.removeBatchIds(BusinessPartnerEnum.SUPPLIER.getValue(), objIds);
        // 重新设置所选分类
        reqVo.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
        List<BpCategoryCorrelation> categoryCorrelations = new LinkedList<>();
        objIds.forEach(i -> reqVo.getCategoryIds().forEach(e -> {
            BpCategoryCorrelation categoryCorrelation = new BpCategoryCorrelation();
            categoryCorrelation.setObjId(i);
            categoryCorrelation.setObjType(reqVo.getObjType());
            categoryCorrelation.setCategoryId(e);
            categoryCorrelations.add(categoryCorrelation);
        }));
        categoryCorrelationService.saveBatch(categoryCorrelations);
    }

    /**
     * 查询全部供货商及相关联系人
     *
     * @param reqVo 查询参数
     * @return 全部供货商
     */
    public BaseResult<Page<BpSupplierArchivesAllListVo>> findSupplierAndContact(BpSupplierArchivesReqVo reqVo) {
        Page<BpSupplierArchivesAllListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
//        修改采购订单不允许修改供货商,所以不用加上此条件
//        // 跟单员选择全部档案权限：采购订单场景，默认使用内销配置(orderType=1)
//        FollowerPermissionService followerPermissionService = SpringUtil.getBean(FollowerPermissionService.class);
//        if (followerPermissionService.isFollowerWithSelectAllArchivePermission(1)) {
//            reqVo.setSelectAllArchive(true);
//            reqVo.getParams().put("dataScope", "");
//        }
//
        Page<BpSupplierArchivesAllListVo> iPage = supplierArchivesBaseMapper.findSupplierAndContact(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 供货商转采购订单
     *
     * @param reqVo 供货商转采购参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> supplierToPurchase(BpSupplierInfoReqVo reqVo) {
        BaseResult<Long> result = purchaseOrderService.supplierToPurchase(reqVo.getSupplierId(),
                reqVo.getSupplierCode(),
                reqVo.getSupplierName());
        return BaseResult.ofSuccess(result.getData());
    }

    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 供货商列表
     */
    @Cacheable(cacheNames = "bp:supplier", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findRecycleBinList(BpSupplierArchivesReqVo reqVo) {
        reqVo.setStatus(BpStatusTypeEnum.RECYCLE_BIN.getVal());
        return findPageAllList(reqVo);
    }

    /**
     * 清空回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge", "sys:contacts"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> clearRecycleBin() {
        // 获取所有在回收站中的供货商
        List<BpSupplierArchivesBase> supplierArchivesBases = supplierArchivesBaseMapper
                .selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .eq(BpSupplierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        List<Long> supplierIds = supplierArchivesBases.stream().map(BpSupplierArchivesBase::getSupplierId).toList();

        // 判断是否有关联产品档案
        List<Long> ids = supplierArchivesBaseMapper.verifyRelationProduct(supplierIds);
        List<Long> delIds = supplierIds.stream().filter(i -> !ids.contains(i)).toList();
        // 删除供货商档案（基础信息）
        if (CollUtil.isNotEmpty(delIds)) {
            supplierArchivesBaseMapper.deleteByIds(delIds);

            // 删除附件
            List<Long> recordIds = bpContactRecordService.getRecordIdsByModuleIds(delIds);
            recordIds.addAll(delIds);
            sysFileService.deleteFileByObjIds(recordIds);

            // 删除联系记录
            bpContactRecordService.deleteByModuleIdList(delIds);
            // 删除银行账户
            bankAccountService.deleteByModuleIdList(delIds);

            // 删除供货商联系人信息
            contactService.deleteByModuleIdList(delIds);

            // 删除关联关系
            categoryCorrelationMapper.removeBatchIds(BusinessPartnerEnum.SUPPLIER.getValue(), delIds);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 恢复回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recoverRecycleBin(List<Long> ids) {
        update(new LambdaUpdateWrapper<BpSupplierArchivesBase>()
                .set(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                .in(BpSupplierArchivesBase::getSupplierId, ids));

        // 恢复档案和whatsapp的关联关系
        applicationEventPublisher.publishEvent(new ArchiveBatchRecoverUpsertVo(ids, BizSourceBillTypeEnum.SUPPLIER));

        return BaseResult.ofSuccess();
    }

    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void emptyImportBatch(List<Long> ids) {
        if (CollUtil.isNotEmpty(ids)) {
            List<BpSupplierArchivesBase> importSupplierArchives = list(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                    .in(BpSupplierArchivesBase::getSupplierId, ids));
            List<Long> importIds = importSupplierArchives.stream().map(BpSupplierArchivesBase::getSupplierId).toList();

            Long count = supplierArchivesBaseMapper.verifyReferenced(importIds);
            if (!NumberConstants.LONG_ZERO.equals(count)) {
                throw new ServiceException(BpErrorCode.BP_HAVE_BEEN_CITED);
            }

            // 删除档案基本信息
            baseMapper.emptyImportBatch(importIds);
            // 删除档案详细信息
            supplierArchivesDetailsMapper.emptyImportBatch(importIds);
            // 删除分类关联信息
            categoryCorrelationMapper.delete(new LambdaQueryWrapper<BpCategoryCorrelation>()
                    .in(BpCategoryCorrelation::getObjId, importIds));
            // 删除分管人关联信息
            chargeUserMapper.delete(new LambdaQueryWrapper<BpChargeUser>().in(BpChargeUser::getObjId, importIds));
            // 删除联系人关联信息
            contactService.physicsDeleteByModuleIds(importIds);
            // 删除银行账户关联信息
            bankAccountService.physicsDeleteByModuleIds(importIds);
        }
    }

    /**
     * app端根据分类id获取档案信息集合
     *
     * @param reqVo 请求参数
     * @return 档案信息集合
     */
    public Page<BpAppArchivesRespVo> listAppArchives(Page<BpAppArchivesRespVo> page, BpAppArchivesReqVo reqVo) {
        return baseMapper.listAppArchives(page, reqVo);
    }

    /**
     * 详情权限校验
     *
     * @param id       供货商档案id
     * @param billType 单据类型（可选，如12=内销订单，13=出口订单，3=采购订单）
     * @param billId   单据ID（可选，订单主键）
     * @return 是否成功
     */
    public BaseResult<Object> detailPermissionCheck(Long id, Integer billType, Long billId) {
        if (ObjectUtil.isNull(id)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_WANT_MANIPULATE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess();
        }
        int isAuth = baseMapper.detailPermissionCheck(id, user.getOrgId(), new PermissionParamVo());
        if (NumberConstants.ONE > isAuth) {
            // 原有权限校验不通过时，再检查跟单员权限
            BaseResult<Object> followerResult = checkFollowerArchivePermission(billType, billId);
            if (followerResult.isSuccess()) {
                return followerResult;
            }
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_NOT_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 检查跟单员档案查看权限
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @return 权限校验结果
     */
    private BaseResult<Object> checkFollowerArchivePermission(Integer billType, Long billId) {
        FollowerPermissionService followerPermissionService = SpringUtil.getBean(FollowerPermissionService.class);
        if (!followerPermissionService.isFollowerWithArchivePermission(billType, billId)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_NOT_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取生产厂家
     *
     * @return 生产厂家信息
     */
    public BaseResult<BpSupplierArchivesBase> findManufacturer() {
        LambdaQueryWrapper<BpSupplierArchivesBase> queryWrapper = new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .select(BpSupplierArchivesBase::getSupplierId, BpSupplierArchivesBase::getSupplierName, BpSupplierArchivesBase::getSupplierCode)
                .eq(BpSupplierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(BpSupplierArchivesBase::getSupplierType, SupplierTypeEnum.MANUFACTURER.getType());
        List<BpSupplierArchivesBase> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(list.get(0));
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<BpSupplierArchivesBase> manages = this.list(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .in(BpSupplierArchivesBase::getSupplierId, ids));
        for (BpSupplierArchivesBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSupplierCode());
            model.setObjId(info.getSupplierId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 根据供货商编码批量查询供货商档案
     *
     * @param orgId 组织id
     * @param codes 供货商编码
     * @return 供货商档案集合
     */
    public List<BpSupplierArchivesBase> listSupplierArchivesByCodes(Long orgId, List<String> codes) {
        return baseMapper.listSupplierArchivesByCodes(orgId, codes);
    }

    /**
     * 根据供货商名称批量查询供货商档案
     *
     * @param orgId 组织id
     * @param names 供货商名称
     * @return 供货商档案集合
     */
    public List<BpSupplierArchivesBase> listSupplierArchivesByNames(Long orgId, List<String> names) {
        if (CollUtil.isEmpty(names)) {
            return new ArrayList<>();
        }
        return baseMapper.listSupplierArchivesByNames(orgId, names);
    }

    /**
     * 分管人漏斗
     *
     * @return 分管人名称
     */
    public BaseResult<Set<UserIdName>> changeUserFunnel(BpSupplierArchivesReqVo bpSupplierArchivesReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(bpSupplierArchivesReqVo, user);
        List<Long> changeUserIds = baseMapper.changeUserFunnel(user.getOrgId(),
                bpSupplierArchivesReqVo.getCategoryId(), bpSupplierArchivesReqVo);
        if (CollUtil.isEmpty(changeUserIds)) {
            return BaseResult.ofSuccess();
        }
        Set<Long> changeUserIdsSet = new HashSet<>(changeUserIds);
        Set<UserIdName> userIdNames = sysUserService.listIdNameByUserIds(changeUserIdsSet);
        return BaseResult.ofSuccess(userIdNames);
    }

    public void handlePageReqVo(BpSupplierArchivesReqVo reqVo, SecurityUserInfo user) {
        // 供货商分类id集合
        List<Long> childrenId = Collections.singletonList(reqVo.getCategoryId());
        // 判断是否查询分类下所有节点数据
        if (Boolean.FALSE.equals(reqVo.getOnlyMySelf())) {
            // 所有节点集合
            childrenId = categoryService.getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.SUPPLIER.getValue());
        }
        reqVo.setCategoryIds(childrenId);
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        // TODO: 2025/7/30 加委外可能需要改成数组
        reqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
    }

    /**
     * 查询数量并缓存到redis中
     *
     * @param reqVo 请求参数
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> batchEditCount(BpSupplierArchivesReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(reqVo, user);
        if (ObjectUtil.equals(reqVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            reqVo.setSupplierIds(null);
        }
        List<BpSupplierArchivesListPageVo> supplierArchivesList = baseMapper.findList(reqVo);
        if (CollUtil.isEmpty(supplierArchivesList)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        List<Long> supplierIds = supplierArchivesList.stream().map(BpSupplierArchivesListPageVo::getSupplierId).collect(Collectors.toList());
        if (ObjectUtil.equals(reqVo.getEditType(), NumberConstants.INTEGER_ONE)
                && supplierIds.size() != reqVo.getSupplierIds().size()) {
            return BaseResult.ofFail(BpErrorCode.BP_SUPPLIER_DATA_CHANGE);
        }
        // 尝试获取锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_SUPPLIER_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(BpErrorCode.BP_SUPPLIER_ARCHIVES_BATCH_MODIFYING);
        }
        try {
            // 缓存到redis中
            String key = RedisDataKeyEnum.SUPPLIER_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), reqVo.getEditId());
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            RedisUtil.listRightPushAll(key, supplierIds);
            RedisUtil.setExpireByKey(key, RedisDataKeyEnum.SUPPLIER_BATCH_UPDATE.getExpire());
            return BaseResult.ofSuccess((long) supplierIds.size());
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }


    /**
     * 批量修改字段
     *
     * @param bpBatchEditReqVo 请求参数
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchEdit(BpBatchEditReqVo bpBatchEditReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_SUPPLIER_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(BpErrorCode.BP_SUPPLIER_ARCHIVES_BATCH_MODIFYING);
        }
        try {
            // 从缓存中取出要修改的数据
            String key = RedisDataKeyEnum.SUPPLIER_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), bpBatchEditReqVo.getEditId());
            if (!RedisUtil.hasKey(key)) {
                throw new ServiceException(BpErrorCode.BP_SUPPLIER_DATA_CHANGE);
            }
            List<Long> supplierIds = new ArrayList<>();
            List<Long> element;
            while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                supplierIds.addAll(element);
                // 分批校验数据（是否都在数据权限中）
                BpSupplierArchivesReqVo reqVo = new BpSupplierArchivesReqVo();
                reqVo.setSupplierIds(element);
                reqVo.setCategoryId(0L);
                reqVo.setOnlyMySelf(false);
                handlePageReqVo(reqVo, user);
                Long supplierCount = baseMapper.findCount(reqVo);
                if (Objects.isNull(supplierCount) || supplierCount != element.size()) {
                    throw new ServiceException(BpErrorCode.BP_SUPPLIER_DATA_CHANGE);
                }
            }
            if (CollUtil.isEmpty(supplierIds)) {
                throw new ServiceException(BpErrorCode.BP_SUPPLIER_DATA_CHANGE);
            }
            BpSupplierArchivesService supplierArchivesService = (BpSupplierArchivesService) AopContext.currentProxy();
            // 执行批量修改
            if (ObjectUtil.equals(bpBatchEditReqVo.getEditType(), NumberConstants.ONE)) {
                supplierArchivesService.doBatchEdit(supplierIds, bpBatchEditReqVo);
                RedisUtil.delete(key);
            } else {
                // 异步修改全部
                // 执行批量修改
                threadPoolTaskExecutor.execute(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        Date start = new Date();
                        log.info("异步批量修改供货商信息开始:{}", start);
                        for (int i = 0; i < supplierIds.size(); i += NumberConstants.ONE_THOUSAND) {
                            int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, supplierIds.size());
                            List<Long> batchCustomerIds = supplierIds.subList(i, endIndex);
                            supplierArchivesService.doBatchEdit(batchCustomerIds, bpBatchEditReqVo);
                        }
                        log.info("异步批量修改供货商信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                    } catch (Exception e) {
                        log.error("bpSupplier batch edit exception：{}", e.getMessage());
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                        RedisUtil.delete(key);
                    }
                });
            }
        } finally {
            // 释放锁
            RedisUtil.unlock(lockKey, 1);
        }
        return BaseResult.ofSuccess();
    }

    @CacheEvict(cacheNames = {"bp:supplier", "bp:charge"}, allEntries = true)
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = BpSupplierEditDataVo.class,
            tablePreFix = TablePreFixEnum.BP, keyPreFix = RedisCachePreFixEnum.BP,
            beanClass = BpEditDataBuildService.class, method = "getSupplierEditData")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> doBatchEdit(List<Long> objIds, BpBatchEditReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (CollUtil.isNotEmpty(reqVo.getCategoryIds())) {
            editCategory(objIds, reqVo);
        }
        if (CollUtil.isNotEmpty(reqVo.getChargeUserIds())) {
            editChargeUser(objIds, reqVo, orgId);
        }
        if (StrUtil.isNotEmpty(reqVo.getSupplierLevel())) {
            BpSupplierArchivesBase bpSupplierArchivesBase = new BpSupplierArchivesBase();
            bpSupplierArchivesBase.setSupplierLevel(CustomerLevelEnum.getValueByLevel(reqVo.getSupplierLevel()));
            baseMapper.updateByPrimaryKeySelective(bpSupplierArchivesBase, objIds);
        }
        return BaseResult.ofSuccess();
    }

    public Map<Long, List<BpChargeUserRespVo>> querySupplierChargeUser(List<Long> supplierIds) {
        List<BpChargeUserRespVo> chargeUserList = baseMapper.querySupplierChargeUser(supplierIds);
        return chargeUserList.stream().collect(Collectors.groupingBy(BpChargeUser::getObjId));
    }

    /**
     * 查询业务伙伴档案资料
     *
     * @param objIds 业务伙伴id集合
     * @return 业务伙伴档案资料集合
     */
    public List<BpArchivesVo> getBpArchiversByObjIds(Set<Long> objIds) {
        return baseMapper.getBpArchiversByObjIds(objIds);
    }

    /**
     * 查询供货商列表 含正常+回收站供货商
     *
     * @param reqVo 查询参数对象
     * @return 供货商列表
     */
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findPageAllList(BpSupplierArchivesReqVo reqVo) {
        Page<BpSupplierArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BpSupplierArchivesListPageVo> iPage = supplierArchivesBaseMapper.findList(page, reqVo);
        // 处理分类名称与分管人名称
        List<BpSupplierArchivesListPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 分类名称和分管人名称的聚合操作
            List<Long> supplierIds = records.stream().map(BpSupplierArchivesListPageVo::getSupplierId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(supplierIds);
            if (CollUtil.isNotEmpty(joinedMap)) {
                records.forEach(i -> {
                    BpJointNameExtRespVo e = joinedMap.get(i.getSupplierId());
                    if (ObjectUtil.isNotNull(e)) {
                        i.setCategoryName(e.getCategoryNames());
                        i.setChargeUserName(e.getChargeUserNames());
                    }
                });
            }
        }
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<Page<InqSupplierInquiryRecordVo>> getInquiryRecord(Long supplierId,
                                                                         InqSupplierInquiryRecordReqVo reqVo) {
        reqVo.setSupplierId(supplierId);
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<InqSaleInquiryRecordVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getInquiryRecord(reqVo, page));
    }
}
