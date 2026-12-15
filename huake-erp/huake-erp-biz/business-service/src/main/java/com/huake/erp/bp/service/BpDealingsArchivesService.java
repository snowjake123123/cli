package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpCategoryCorrelationMapper;
import com.huake.erp.bp.dao.BpChargeUserMapper;
import com.huake.erp.bp.dao.BpDealingsArchivesBaseMapper;
import com.huake.erp.bp.dao.BpDealingsArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesDetails;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpDealingEditDataVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesBaseVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesDetailsVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCategoryCorrelationRespVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveBatchRecoverUpsertVo;
import com.huake.erp.common.vo.ArchiveDelVo;
import com.huake.erp.common.vo.ArchiveOperateContext;
import com.huake.erp.common.vo.ArchiveUpsertVo;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.hutool.core.util.ObjectUtil.isNotNull;
import static cn.hutool.core.util.ObjectUtil.isNull;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.DEALINGS_FOLLOW_UP_ATTACHMENT, FileObjTypeEnum.DEALINGS_CONTACT_RECORD_MAIN_BODY,
        FileObjTypeEnum.DEALINGS_CERTIFICATION})
public class BpDealingsArchivesService extends ServiceImpl<BpDealingsArchivesBaseMapper, BpDealingsArchivesBase> implements IFileObjService {
    @Resource
    private BpDealingsArchivesBaseMapper dealingsArchivesBaseMapper;
    @Resource
    private BpDealingsArchivesDetailsMapper dealingsArchivesDetailsMapper;
    @Resource
    private BpChargeUserMapper chargeUserMapper;
    @Resource
    private BpCategoryCorrelationMapper categoryCorrelationMapper;
    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private BpCategoryCorrelationService categoryCorrelationService;
    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpCommonService commonService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysContactService contactService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private BpContactRecordService bpContactRecordService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;


    /**
     * 新增服务商档案信息
     *
     * @param bpDealingsArchivesInfoVo 服务商档案信息实体类
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:dealings", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BusinessPartnerInsertRespVo> save(BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo) {

        SecurityUserInfo user = SecurityUtil.getUser();
        // 服务商基础档案信息
        BpDealingsArchivesBaseVo archivesBaseVo = bpDealingsArchivesInfoVo.getDealingsArchivesBaseVo();
        // 服务商详细档案信息
        BpDealingsArchivesDetailsVo archivesDetailsVo = bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo();
        // 校验同名服务商
        BpDealingsArchivesBase isNamesake =
                dealingsArchivesBaseMapper.selectOne(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                        .eq(BpDealingsArchivesBase::getOrgId, user.getOrgId())
                        .eq(BpDealingsArchivesBase::getDealingsName, archivesBaseVo.getDealingsName()));
        if (isNotNull(isNamesake)) {
            return BaseResult.ofFail(BpErrorCode.BP_DEALING_ARCHIVES_NAME_EXIST);
        }

        // 校验统一社会信用代码
        long count = dealingsArchivesDetailsMapper
                .getCertificatesNo(archivesDetailsVo.getCertificatesNo(), user.getOrgId(), null);
        if (count > 0) {
            return BaseResult.ofFail(BpErrorCode.BP_ARCHIVES_CERTIFICATES_NO_EXIST);
        }

        BpDealingsArchivesBase archivesBase = new BpDealingsArchivesBase();
        BeanUtils.copyProperties(archivesBaseVo, archivesBase);
        archivesBase.setDealingsId(IdWorker.getId());
        archivesBase.setOrgId(user.getOrgId());
        archivesBase.setCreateName(user.getRealName());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CORRESPONDENCE_UNITS, BizSourceBillTypeEnum.CORRESPONDENT,
                archivesBase.getDealingsId(), archivesBase.getDealingsCode(), user.getOrgId(), user.getTenantId());
        archivesBase.setDealingsCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 持久化数据（基础信息）
        dealingsArchivesBaseMapper.insert(archivesBase);
        // 持久化信息（详细数据）
        BpDealingsArchivesDetails archivesDetails = new BpDealingsArchivesDetails();
        BeanUtils.copyProperties(archivesDetailsVo, archivesDetails);
        archivesDetails.setDealingsId(archivesBase.getDealingsId());
        dealingsArchivesDetailsMapper.insert(archivesDetails);
        // 持久化分管人信息
        chargeUserService.insertChargeUser(archivesBaseVo.getChargeUserIds(),
                archivesBase.getDealingsId(),
                BusinessPartnerEnum.DEALINGS.getValue());
        // 持久化服务商分类关联信息
        categoryCorrelationService.insertBatch(archivesBaseVo.getCategoryIds(),
                archivesBase.getDealingsId(),
                BusinessPartnerEnum.DEALINGS.getValue());
        commonService.contactAndBankVerify(bpDealingsArchivesInfoVo.getBankAccountVo());
        contactAndBankHandle(bpDealingsArchivesInfoVo, archivesBase);
        // 响应结果
        BusinessPartnerInsertRespVo insertRespResult = new BusinessPartnerInsertRespVo();
        insertRespResult.setBpId(archivesBase.getDealingsId());

        return BaseResult.ofSuccess(insertRespResult);
    }

    private void contactAndBankHandle(BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo,
                                      BpDealingsArchivesBase archivesBase) {
        // 持久化联系人信息
        if (CollUtil.isNotEmpty(bpDealingsArchivesInfoVo.getSysContactVo())) {
            contactService.updateBatch(archivesBase.getDealingsId(), ModuleConstants.BP,
                    bpDealingsArchivesInfoVo.getSysContactVo());

            // 存储档案和whatsapp的关联关系
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            applicationEventPublisher.publishEvent(new ArchiveUpsertVo(archivesBase.getDealingsId(),
                    BizSourceBillTypeEnum.CORRESPONDENT, OperateTypeEnum.EDIT,
                    ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));
        }
        // 持久化银行账户
        if (CollUtil.isNotEmpty(bpDealingsArchivesInfoVo.getBankAccountVo())) {
            bankAccountService.updateBatch(archivesBase.getDealingsId(), bpDealingsArchivesInfoVo.getBankAccountVo());
        }
    }

    /**
     * 删除服务商档案信息
     *
     * @param ids 服务商档案id
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:dealings", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> remove(List<Long> ids) {
        // 校验参数
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 删除档案信息（加入回收站）
        update(new LambdaUpdateWrapper<BpDealingsArchivesBase>()
                .set(BpDealingsArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal())
                .in(BpDealingsArchivesBase::getDealingsId, ids));
        // 删除档案详细信息
        applicationEventPublisher.publishEvent(new ArchiveDelVo(ids, BizSourceBillTypeEnum.CORRESPONDENT));
        return BaseResult.ofSuccess();
    }

    /**
     * 修改服务商档案信息
     *
     * @param bpDealingsArchivesInfoVo 修改参数实体类
     * @param bpDealingEditDataVo      修改记录连带数据，更新后的新数据
     * @param dealingsId               服务商id
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:dealings", "bp:charge"}, allEntries = true)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = BpDealingEditDataVo.class,
            tablePreFix = TablePreFixEnum.BP, keyPreFix = RedisCachePreFixEnum.BP,
            beanClass = BpEditDataBuildService.class, method = "getDealingsEditData")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo,
                                   BpDealingEditDataVo bpDealingEditDataVo, Long dealingsId) {
        // 校验参数
        BpDealingsArchivesBase dealingsArchivesBase = dealingsArchivesBaseMapper.selectById(dealingsId);
        if (isNull(dealingsArchivesBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 修改服务商档案基本信息
        if (isNotNull(bpDealingsArchivesInfoVo)
                && isNotNull(bpDealingsArchivesInfoVo.getDealingsArchivesBaseVo())) {
            BpDealingsArchivesBaseVo archivesBaseVo = bpDealingsArchivesInfoVo.getDealingsArchivesBaseVo();
            // 服务商名称判重
            BpDealingsArchivesBase byDealingsName = dealingsArchivesBaseMapper.selectOne(
                    new LambdaQueryWrapper<BpDealingsArchivesBase>()
                            .eq(BpDealingsArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                            .eq(BpDealingsArchivesBase::getDealingsName, archivesBaseVo.getDealingsName())
                            .ne(BpDealingsArchivesBase::getDealingsId, dealingsId));
            if (isNotNull(byDealingsName)) {
                return BaseResult.ofFail(BpErrorCode.BP_DEALING_ARCHIVES_NAME_EXIST);
            }
            editArchivesBase(dealingsId, archivesBaseVo, dealingsArchivesBase);
        }

        // 修改供货商详细档案信息
        if (isNotNull(bpDealingsArchivesInfoVo) && isNotNull(bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo())) {
            BpDealingsArchivesDetailsVo bpDealingsArchivesDetailsVo =
                    bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo();
            // 校验统一社会信用代码
            if (StringUtils.isNotBlank(bpDealingsArchivesDetailsVo.getCertificatesNo())) {
                long count = dealingsArchivesDetailsMapper
                        .getCertificatesNo(bpDealingsArchivesDetailsVo.getCertificatesNo(),
                                user.getOrgId(), dealingsId);
                if (count > 0) {
                    return BaseResult.ofFail(BpErrorCode.BP_ARCHIVES_CERTIFICATES_NO_EXIST);
                }
            }
            // 更新供货商档案详细信息
            BpDealingsArchivesDetails dealingsArchivesDetails = new BpDealingsArchivesDetails();
            BeanUtils.copyProperties(bpDealingsArchivesDetailsVo, dealingsArchivesDetails);
            dealingsArchivesDetails.setDetailsId(null);
            dealingsArchivesDetails.setDealingsId(dealingsId);
            //判断countryId,province_id,cityId是否为空,如果cityId为空将countryName,provinceName,cityName也置为空
            if (Objects.isNull(dealingsArchivesDetails.getCityId())) {
                dealingsArchivesDetails.setCityName(null);
            }
            if (Objects.isNull(dealingsArchivesDetails.getCountryId())) {
                dealingsArchivesDetails.setCountryName(null);
            }
            if (Objects.isNull(dealingsArchivesDetails.getProvinceId())) {
                dealingsArchivesDetails.setProvinceName(null);
            }
            dealingsArchivesDetailsMapper.update(dealingsArchivesDetails,
                    new LambdaQueryWrapper<BpDealingsArchivesDetails>()
                            .eq(BpDealingsArchivesDetails::getDealingsId, dealingsId));
        }
        commonService.contactAndBankVerify(bpDealingsArchivesInfoVo.getBankAccountVo());
        otherInfoHandle(bpDealingsArchivesInfoVo, dealingsId);

        return BaseResult.ofSuccess(bpDealingEditDataVo);
    }

    private void otherInfoHandle(BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo, Long dealingsId) {
        // 修改联系人
        contactService.updateBatch(dealingsId, ModuleConstants.BP, bpDealingsArchivesInfoVo.getSysContactVo());
        // 修改银行信息
        bankAccountService.updateBatch(dealingsId, bpDealingsArchivesInfoVo.getBankAccountVo());

        // 存储档案和whatsapp的关联关系
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        applicationEventPublisher.publishEvent(new ArchiveUpsertVo(dealingsId, BizSourceBillTypeEnum.CORRESPONDENT,
                OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));
    }

    public void editArchivesBase(Long dealingsId, BpDealingsArchivesBaseVo archivesBaseVo, BpDealingsArchivesBase one) {
        LambdaQueryWrapper<BpChargeUser> queryWrapper = new LambdaQueryWrapper<BpChargeUser>()
                .eq(BpChargeUser::getObjType, BusinessPartnerEnum.DEALINGS.getValue())
                .eq(BpChargeUser::getObjId, dealingsId);
        List<BpChargeUser> bpChargeUsers = chargeUserMapper.selectList(queryWrapper);
        List<Long> dbChargeUserIds = bpChargeUsers.stream().map(BpChargeUser::getUserId).toList();
        Set<Long> subtract = new HashSet<>(CollUtil.subtractToList(dbChargeUserIds, archivesBaseVo.getChargeUserIds()));
        // 客户分管人被剔除后 删除该服务商分管人的线索邮件
        if (CollUtil.isNotEmpty(subtract)) {
            Map<Long, Set<Long>> removeCustomerUserIdMap = new HashMap<>();
            removeCustomerUserIdMap.put(dealingsId, subtract);
            crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);
        }

        // 更新分管人信息(删除现有关联)
        chargeUserMapper.delete(queryWrapper);
        // 更新分管人信息(添加新增关联)
        chargeUserService.insertChargeUser(archivesBaseVo.getChargeUserIds(), dealingsId,
                BusinessPartnerEnum.DEALINGS.getValue());

        // 更新服务商关联分类信息(删除现有关联)
        categoryCorrelationMapper.delete(new LambdaQueryWrapper<BpCategoryCorrelation>()
                .eq(BpCategoryCorrelation::getObjType, BusinessPartnerEnum.DEALINGS.getValue())
                .eq(BpCategoryCorrelation::getObjId, dealingsId));
        // 更新服务商关联分类信息(添加新增关联)
        List<Long> categoryIds = archivesBaseVo.getCategoryIds();
        categoryCorrelationService.insertBatch(categoryIds, dealingsId, BusinessPartnerEnum.DEALINGS.getValue());

        // 更新服务商档案基础信息
        BeanUtils.copyProperties(archivesBaseVo, one);
        one.setDealingsId(dealingsId);
        one.setDealingsCode(null);
        dealingsArchivesBaseMapper.updateById(one);
    }

    /**
     * 分页查询服务商列表
     *
     * @param reqVo 查询参数对象
     * @return 服务商列表
     */
    @Cacheable(cacheNames = "bp:dealings", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findList(BpDealingsArchivesReqVo reqVo) {
        Page<BpDealingsArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        List<Long> childrenId = Collections.singletonList(reqVo.getCategoryId());
        // 判断是否查询分类下所有节点数据
        if (Boolean.FALSE.equals(reqVo.getOnlyMySelf())) {
            // 所有节点集合
            childrenId = categoryService.getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.DEALINGS.getValue());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setCategoryIds(childrenId);
        // 获取子节点下所有的档案数据
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BpDealingsArchivesListPageVo> iPage = dealingsArchivesBaseMapper.findList(page, reqVo);
        // 聚合分类名称
        List<BpDealingsArchivesListPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> dealingsIds = records.stream().map(BpDealingsArchivesListPageVo::getDealingsId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(dealingsIds);
            if (CollUtil.isNotEmpty(joinedMap)) {
                records.forEach(i -> {
                    BpJointNameExtRespVo e = joinedMap.get(i.getDealingsId());
                    if (ObjectUtil.isNotNull(e)) {
                        i.setCategoryName(e.getCategoryNames());
                        i.setChargeUserName(e.getChargeUserNames());
                    }
                });
            }
        }
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询全部服务商列表
     *
     * @param dealingsArchivesReqVo 查询参数对象
     * @return 所有服务商列表
     */
    public BaseResult<List<BpDealingsArchivesListPageVo>> findAll(BpDealingsArchivesReqVo dealingsArchivesReqVo) {
        List<Long> childId = categoryService
                .getChildrenId(dealingsArchivesReqVo.getCategoryId(), BusinessPartnerEnum.DEALINGS.getValue());
        // 根据节点id查询节点下所有供货商id
        List<Long> dealingsIds = dealingsArchivesBaseMapper.listDealingsIdsByCategoryId(childId);
        dealingsArchivesReqVo.setDealingsIds(dealingsIds);
        // 获取子节点下所有的档案数据
        dealingsArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpDealingsArchivesListPageVo> list = dealingsArchivesBaseMapper.findList(dealingsArchivesReqVo);
        return BaseResult.ofSuccess(list);
    }

    /**
     * 根据id查询服务商信息
     *
     * @param id 服务商id
     * @return 服务商信息
     */
    public BaseResult<BpDealingsArchivesExtRespVo> getById(Long id) {
        BpDealingsArchivesBase dealingsArchivesBase = dealingsArchivesBaseMapper.selectById(id);
        // 档案属于其它组织时按无数据处理，避免用其它组织的id查看档案
        if (isNull(dealingsArchivesBase) || !Objects.equals(dealingsArchivesBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        // 构建响应对象
        BpDealingsArchivesExtRespVo dealingsArchives = new BpDealingsArchivesExtRespVo();
        // 获取服务商档案基础信息
        BeanUtils.copyProperties(dealingsArchivesBase, dealingsArchives);
        // 设置服务商分管人信息
        List<BpChargeUserRespVo> chargeUserList =
                chargeUserMapper.findByObjId(id, BusinessPartnerEnum.DEALINGS.getValue());
        dealingsArchives.setChargeUserList(chargeUserList);
        // 设置服务商分类
        List<BpCategoryCorrelationRespVo> categoryCorrelationList =
                categoryCorrelationMapper.findByObjId(id, BusinessPartnerEnum.DEALINGS.getValue());
        dealingsArchives.setCategoryList(categoryCorrelationList);
        // 设置服务商档案详细信息
        BpDealingsArchivesDetails dealingsArchivesDetails = dealingsArchivesDetailsMapper
                .selectOne(new LambdaQueryWrapper<BpDealingsArchivesDetails>()
                        .eq(BpDealingsArchivesDetails::getDealingsId, id));
        dealingsArchives.setDealingsArchivesDetails(dealingsArchivesDetails);
        // 附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        dealingsArchives.setFileResps(fileRespList);
        // 根据字典表获取字典值 付款条件
        Map<String, String> paymentTermsMap = DictUtils
                .selectDictByType(DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        dealingsArchives.setPaymentTerms(paymentTermsMap
                .getOrDefault(String.valueOf(dealingsArchivesDetails.getPaymentClause()), StringUtils.EMPTY));
        return BaseResult.ofSuccess(dealingsArchives);
    }


    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 服务商列表
     */
    @Cacheable(cacheNames = "bp:dealings", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findRecycleBinList(BpDealingsArchivesReqVo reqVo) {
        reqVo.setStatus(BpStatusTypeEnum.RECYCLE_BIN.getVal());
        return findPageAllList(reqVo);
    }

    /**
     * 清空回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:dealings", "bp:charge", "sys:contacts"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> clearRecycleBin() {
        // 获取回收站里所有承运商id
        List<BpDealingsArchivesBase> carrierArchivesBases = dealingsArchivesBaseMapper
                .selectList(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                        .eq(BpDealingsArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        List<Long> dealingsIds = carrierArchivesBases.stream().map(BpDealingsArchivesBase::getDealingsId).toList();
        // 删除服务商档案（基础信息）
        if (CollUtil.isNotEmpty(dealingsIds)) {
            dealingsArchivesBaseMapper.deleteByIds(dealingsIds);

            // 删除附件 服务商关联的附件 + 联系记录的附件
            List<Long> recordIds = bpContactRecordService.getRecordIdsByModuleIds(dealingsIds);
            recordIds.addAll(dealingsIds);
            sysFileService.deleteFileByObjIds(recordIds);

            // 删除联系记录
            bpContactRecordService.deleteByModuleIdList(dealingsIds);
            // 删除银行账户
            bankAccountService.deleteByModuleIdList(dealingsIds);
            // 删除服务商联系人信息
            contactService.deleteByModuleIdList(dealingsIds);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 恢复回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:dealings", "bp:charge", "sys:contacts"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recoverRecycleBin(List<Long> ids) {
        update(new LambdaUpdateWrapper<BpDealingsArchivesBase>()
                .set(BpDealingsArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                .in(BpDealingsArchivesBase::getDealingsId, ids));

        // 恢复档案和whatsapp的关联关系
        applicationEventPublisher.publishEvent(new ArchiveBatchRecoverUpsertVo(ids, BizSourceBillTypeEnum.CORRESPONDENT));
        return BaseResult.ofSuccess();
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
     * 服务商档案详情权限校验
     *
     * @param id 服务商档案id
     * @return 是否成功
     */
    public BaseResult<Object> detailPermissionCheck(Long id) {
        if (isNull(id)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_WANT_MANIPULATE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess();
        }
        int isAuth = dealingsArchivesBaseMapper.detailPermissionCheck(id, user.getOrgId(), new PermissionParamVo());
        if (NumberConstants.ONE < isAuth) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_NOT_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * @param dealingsIds 服务商id集合
     * @return 服务商详细信息
     */
    public List<BpDealingsArchivesDetails> selectDealingsArchivesIds(List<Long> dealingsIds) {
        LambdaQueryWrapper<BpDealingsArchivesDetails> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BpDealingsArchivesDetails::getDealingsId, dealingsIds);
        return dealingsArchivesDetailsMapper.selectList(queryWrapper);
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
        List<BpDealingsArchivesBase> manages = this.list(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                .in(BpDealingsArchivesBase::getDealingsId, ids));
        for (BpDealingsArchivesBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getDealingsCode());
            model.setObjId(info.getDealingsId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 查询服务商列表 含正常+回收站服务商
     *
     * @param reqVo 查询参数对象
     * @return 服务商列表
     */
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findPageAllList(BpDealingsArchivesReqVo reqVo) {
        Page<BpDealingsArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BpDealingsArchivesListPageVo> iPage = dealingsArchivesBaseMapper.findList(page, reqVo);
        // 聚合分类名称
        List<BpDealingsArchivesListPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> dealingsIds = records.stream().map(BpDealingsArchivesListPageVo::getDealingsId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(dealingsIds);
            if (CollUtil.isNotEmpty(joinedMap)) {
                records.forEach(i -> {
                    BpJointNameExtRespVo e = joinedMap.get(i.getDealingsId());
                    if (ObjectUtil.isNotNull(e)) {
                        i.setCategoryName(e.getCategoryNames());
                        i.setChargeUserName(e.getChargeUserNames());
                    }
                });
            }
        }
        return BaseResult.ofSuccess(iPage);
    }
}
