package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpCarrierArchivesBaseMapper;
import com.huake.erp.bp.dao.BpCarrierArchivesDetailsMapper;
import com.huake.erp.bp.dao.BpCategoryCorrelationMapper;
import com.huake.erp.bp.dao.BpChargeUserMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpCarrierArchivesDetails;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpCarrierArchivesBaseVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesDetailsVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpCarrierEditDataVo;
import com.huake.erp.bp.vo.req.BpCarrierRecordReqVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpCarrierRecordRespVo;
import com.huake.erp.bp.vo.resp.BpCategoryCorrelationRespVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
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
import com.huake.erp.file.service.SysFileRelatedService;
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
import com.huake.erp.model.base.vo.DownListVo;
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
 * 承运商档案信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.CARRIER_CERTIFICATION, FileObjTypeEnum.CARRIER_CONTACT_RECORD_MAIN_BODY,
        FileObjTypeEnum.CARRIER_FOLLOW_UP_ATTACHMENT})
public class BpCarrierArchivesService extends ServiceImpl<BpCarrierArchivesBaseMapper, BpCarrierArchivesBase> implements IFileObjService {
    @Resource
    private BpCarrierArchivesBaseMapper carrierArchivesBaseMapper;
    @Resource
    private BpCarrierArchivesDetailsMapper carrierArchivesDetailsMapper;
    @Resource
    private BpChargeUserMapper chargeUserMapper;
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
    private BpCommonService commonService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysContactService contactService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private BpCarrierServiceItemService carrierServiceItemService;
    @Resource
    private BpContactRecordService bpContactRecordService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 新增承运商档案信息
     *
     * @param carrierArchivesInfoVo 承运商档案信息实体类
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:carrier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BusinessPartnerInsertRespVo> save(BpCarrierArchivesInfoVo carrierArchivesInfoVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 承运商基础档案信息
        BpCarrierArchivesBaseVo archivesBaseVo = carrierArchivesInfoVo.getCarrierArchivesBaseVo();
        // 承运商详细档案信息
        BpCarrierArchivesDetailsVo archivesDetailsVo = carrierArchivesInfoVo.getCarrierArchivesDetailsVo();
        // 校验同名及相同社会统一社会码
        BaseResult<BusinessPartnerInsertRespVo> result = verifyParam(archivesBaseVo.getCarrierName(),
                archivesDetailsVo.getCertificatesNo(), user.getOrgId());
        if (!result.isSuccess()) {
            return result;
        }

        BpCarrierArchivesBase archivesBase = new BpCarrierArchivesBase();
        BeanUtils.copyProperties(archivesBaseVo, archivesBase);
        archivesBase.setCarrierId(IdWorker.getId());
        archivesBase.setOrgId(user.getOrgId());
        archivesBase.setCreateName(user.getRealName());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CARRIERS, BizSourceBillTypeEnum.CARRIER,
                archivesBase.getCarrierId(), archivesBase.getCarrierCode(), user.getOrgId(), user.getTenantId());
        archivesBase.setCarrierCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 持久化数据（基础信息）
        carrierArchivesBaseMapper.insert(archivesBase);
        // 持久化信息（详细数据）
        BpCarrierArchivesDetails carrierArchivesDetails = new BpCarrierArchivesDetails();
        BeanUtils.copyProperties(archivesDetailsVo, carrierArchivesDetails);
        carrierArchivesDetails.setCarrierId(archivesBase.getCarrierId());
        carrierArchivesDetailsMapper.insert(carrierArchivesDetails);
        // 持久化分管人关联信息
        chargeUserService.insertChargeUser(archivesBaseVo.getChargeUserIds(),
                archivesBase.getCarrierId(),
                BusinessPartnerEnum.CARRIER.getValue());
        // 持久化供货商分类关联信息
        categoryCorrelationService.insertBatch(archivesBaseVo.getCategoryIds(),
                archivesBase.getCarrierId(),
                BusinessPartnerEnum.CARRIER.getValue());
        // 持久化服务项目
        if (ObjectUtil.isNotNull(carrierArchivesInfoVo.getServiceItemList())) {
            carrierServiceItemService.insertBatch(archivesBase.getCarrierId(),
                    carrierArchivesInfoVo.getServiceItemList());
        }
        commonService.contactAndBankVerify(carrierArchivesInfoVo.getBankAccountVo());
        contactAndBankHandle(carrierArchivesInfoVo, archivesBase);
        // 响应结果
        BusinessPartnerInsertRespVo insertRespResult = new BusinessPartnerInsertRespVo();
        insertRespResult.setBpId(archivesBase.getCarrierId());
        insertRespResult.setBpCode(carrierArchivesInfoVo.getCarrierArchivesBaseVo().getCarrierCode());

        return BaseResult.ofSuccess(insertRespResult);
    }

    private void contactAndBankHandle(BpCarrierArchivesInfoVo carrierArchivesInfoVo,
                                      BpCarrierArchivesBase archivesBase) {
        // 持久化联系人信息
        if (CollUtil.isNotEmpty(carrierArchivesInfoVo.getSysContactVo())) {
            contactService.updateBatch(archivesBase.getCarrierId(), ModuleConstants.BP,
                    carrierArchivesInfoVo.getSysContactVo());

            // 存储档案和whatsapp的关联关系
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            applicationEventPublisher.publishEvent(new ArchiveUpsertVo(archivesBase.getCarrierId(), BizSourceBillTypeEnum.CARRIER,
                    OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));
        }
        // 持久化银行账户
        if (CollUtil.isNotEmpty(carrierArchivesInfoVo.getBankAccountVo())) {
            bankAccountService.updateBatch(archivesBase.getCarrierId(), carrierArchivesInfoVo.getBankAccountVo());
        }

    }

    /**
     * 校验参数
     *
     * @param carrierName    承运商名称
     * @param certificatesNo 社会统一信用码
     * @return 成功 or 失败
     */
    private BaseResult<BusinessPartnerInsertRespVo> verifyParam(String carrierName, String certificatesNo, Long orgId) {
        // 校验同名承运商
        BpCarrierArchivesBase namesake =
                carrierArchivesBaseMapper.selectOne(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                        .eq(BpCarrierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(BpCarrierArchivesBase::getCarrierName, carrierName));
        if (isNotNull(namesake)) {
            return BaseResult.ofFail(BpErrorCode.BP_CARRIER_ARCHIVES_NAME_EXIST);
        }
        // 校验统一社会信用代码
        long count = carrierArchivesDetailsMapper.getCertificatesNo(certificatesNo, orgId, null);
        if (count > 0) {
            return BaseResult.ofFail(BpErrorCode.BP_ARCHIVES_CERTIFICATES_NO_EXIST);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除承运商档案信息(放入回收站)
     *
     * @param ids 承运商档案id
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:carrier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> remove(List<Long> ids) {
        // 校验参数
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 判断承运商是否被其他单据引用切
        if (Boolean.TRUE.equals(carrierArchivesBaseMapper.verifyReferenced(ids))) {
            return BaseResult.ofFail(BpErrorCode.BP_HAVE_BEEN_CITED);
        }

        // 删除档案信息（加入回收站）
        update(new LambdaUpdateWrapper<BpCarrierArchivesBase>()
                .set(BpCarrierArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal())
                .in(BpCarrierArchivesBase::getCarrierId, ids));

        // 删除档案详细信息
        applicationEventPublisher.publishEvent(new ArchiveDelVo(ids, BizSourceBillTypeEnum.CARRIER));
        return BaseResult.ofSuccess();
    }

    /**
     * 修改承运商档案信息
     *
     * @param bpCarrierArchivesInfoVo 修改参数实体类
     * @param bpCarrierEditDataVo     修改记录连带参数，新数据
     * @param carrierId               承运商id
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:carrier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = BpCarrierEditDataVo.class,
            tablePreFix = TablePreFixEnum.BP, keyPreFix = RedisCachePreFixEnum.BP,
            beanClass = BpEditDataBuildService.class, method = "getCarrierEditData")
    public BaseResult<Object> edit(BpCarrierArchivesInfoVo bpCarrierArchivesInfoVo,
                                   BpCarrierEditDataVo bpCarrierEditDataVo, Long carrierId) {
        // 校验参数
        BpCarrierArchivesBase archivesBase = carrierArchivesBaseMapper.selectById(carrierId);
        if (isNull(archivesBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }

        // 修改承运商档案基本信息
        if (isNotNull(bpCarrierArchivesInfoVo)
                && isNotNull(bpCarrierArchivesInfoVo.getCarrierArchivesBaseVo())) {
            BpCarrierArchivesBaseVo archivesBaseVo = bpCarrierArchivesInfoVo.getCarrierArchivesBaseVo();
            // 承运商名称判重
            BpCarrierArchivesBase namesake = carrierArchivesBaseMapper.selectOne(
                    new LambdaQueryWrapper<BpCarrierArchivesBase>()
                            .eq(BpCarrierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                            .eq(BpCarrierArchivesBase::getCarrierName, archivesBaseVo.getCarrierName())
                            .ne(BpCarrierArchivesBase::getCarrierId, carrierId));
            if (isNotNull(namesake)) {
                return BaseResult.ofFail(BpErrorCode.BP_CARRIER_ARCHIVES_NAME_EXIST);
            }
            editArchivesBase(carrierId, archivesBase, archivesBaseVo, BusinessPartnerEnum.CARRIER.getValue());
        }

        // 修改供货商详细档案信息
        if (isNotNull(bpCarrierArchivesInfoVo) && isNotNull(bpCarrierArchivesInfoVo.getCarrierArchivesDetailsVo())) {
            SecurityUserInfo user = SecurityUtil.getUser();
            BpCarrierArchivesDetailsVo bpCarrierArchivesDetailsVo = bpCarrierArchivesInfoVo
                    .getCarrierArchivesDetailsVo();
            // 校验统一社会信用代码
            long count = carrierArchivesDetailsMapper.getCertificatesNo(bpCarrierArchivesDetailsVo.getCertificatesNo(), user.getOrgId(), carrierId);
            if (count > 0) {
                return BaseResult.ofFail(BpErrorCode.BP_ARCHIVES_CERTIFICATES_NO_EXIST);
            }
            // 更新供货商档案详细信息
            BpCarrierArchivesDetails carrierArchivesDetails = new BpCarrierArchivesDetails();
            BeanUtils.copyProperties(bpCarrierArchivesDetailsVo, carrierArchivesDetails);
            carrierArchivesDetails.setDetailsId(null);
            carrierArchivesDetails.setCarrierId(carrierId);
            //判断countryId,province_id,cityId是否为空,如果cityId为空将countryName,provinceName,cityName也置为空
            if (Objects.isNull(carrierArchivesDetails.getCityId())) {
                carrierArchivesDetails.setCityName(null);
            }
            if (Objects.isNull(carrierArchivesDetails.getCountryId())) {
                carrierArchivesDetails.setCountryName(null);
            }
            if (Objects.isNull(carrierArchivesDetails.getProvinceId())) {
                carrierArchivesDetails.setProvinceName(null);
            }
            carrierArchivesDetailsMapper.update(carrierArchivesDetails,
                    new LambdaQueryWrapper<BpCarrierArchivesDetails>()
                            .eq(BpCarrierArchivesDetails::getCarrierId, carrierId));
        }
        commonService.contactAndBankVerify(bpCarrierArchivesInfoVo.getBankAccountVo());
        otherInfoHandle(bpCarrierArchivesInfoVo, carrierId);

        return BaseResult.ofSuccess(bpCarrierEditDataVo);
    }

    private void otherInfoHandle(BpCarrierArchivesInfoVo bpCarrierArchivesInfoVo, Long id) {
        // 修改服务项目
        if (ObjectUtil.isNotNull(bpCarrierArchivesInfoVo.getServiceItemList())) {
            carrierServiceItemService.editBatch(id, bpCarrierArchivesInfoVo.getServiceItemList());
        }
        // 修改联系人
        contactService.updateBatch(id, ModuleConstants.BP,
                bpCarrierArchivesInfoVo.getSysContactVo());
        // 修改银行信息
        bankAccountService.updateBatch(id, bpCarrierArchivesInfoVo.getBankAccountVo());

        // 存储档案和whatsapp的关联关系
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        applicationEventPublisher.publishEvent(new ArchiveUpsertVo(id, BizSourceBillTypeEnum.CARRIER,
                OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));
    }

    /**
     * 更新档案基础信息
     *
     * @param carrierId      档案id
     * @param archivesBase   源档案信息
     * @param archivesBaseVo 修改的档案信息
     * @param objType        关联类型
     */
    public void editArchivesBase(Long carrierId, BpCarrierArchivesBase archivesBase, BpCarrierArchivesBaseVo archivesBaseVo, Integer objType) {

        LambdaQueryWrapper<BpChargeUser> queryWrapper = new LambdaQueryWrapper<BpChargeUser>().eq(BpChargeUser::getObjType, objType).eq(BpChargeUser::getObjId, carrierId);
        List<BpChargeUser> bpChargeUsers = chargeUserMapper.selectList(queryWrapper);
        List<Long> dbChargeUserIds = bpChargeUsers.stream().map(BpChargeUser::getUserId).toList();
        Set<Long> subtract = new HashSet<>(CollUtil.subtractToList(dbChargeUserIds, archivesBaseVo.getChargeUserIds()));
        // 客户分管人被剔除后 删除该承运商分管人的线索邮件
        if (CollUtil.isNotEmpty(subtract)) {
            Map<Long, Set<Long>> removeCustomerUserIdMap = new HashMap<>();
            removeCustomerUserIdMap.put(carrierId, subtract);
            crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);
        }

        // 更新分管人信息(删除现有关联)
        chargeUserMapper.delete(queryWrapper);
        // 更新分管人信息(添加新增关联)
        chargeUserService.insertChargeUser(archivesBaseVo.getChargeUserIds(), carrierId, objType);

        // 更新承运商关联分类信息(删除现有关联)
        categoryCorrelationMapper.delete(new LambdaQueryWrapper<BpCategoryCorrelation>()
                .eq(BpCategoryCorrelation::getObjType, objType)
                .eq(BpCategoryCorrelation::getObjId, carrierId));
        // 更新承运商关联分类信息(添加新增关联)
        categoryCorrelationService.insertBatch(archivesBaseVo.getCategoryIds(), carrierId, objType);

        // 更新承运商档案基础信息
        BeanUtils.copyProperties(archivesBaseVo, archivesBase);
        archivesBase.setCarrierId(carrierId);
        archivesBase.setCarrierCode(null);
        carrierArchivesBaseMapper.updateById(archivesBase);
    }

    /**
     * 分页查询承运商列表
     *
     * @param reqVo 查询参数对象
     * @return 承运商列表
     */
    @Cacheable(cacheNames = "bp:carrier", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findList(BpCarrierArchivesReqVo reqVo) {
        Page<BpCarrierArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        List<Long> childrenId = Collections.singletonList(reqVo.getCategoryId());
        // 判断是否查询分类下所有节点数据
        if (Boolean.FALSE.equals(reqVo.getOnlyMySelf())) {
            // 所有节点集合
            childrenId = categoryService.getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.CARRIER.getValue());
        }
        reqVo.setCategoryIds(childrenId);
        // 获取子节点下所有的档案数据
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BpCarrierArchivesListPageVo> iPage = carrierArchivesBaseMapper.findList(page, reqVo);
        // 聚合分类名称和分管人名称
        List<BpCarrierArchivesListPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> carrierIds = records.stream().map(BpCarrierArchivesListPageVo::getCarrierId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(carrierIds);
            records.forEach(i -> {
                BpJointNameExtRespVo e = joinedMap.get(i.getCarrierId());
                if (ObjectUtil.isNotNull(e)) {
                    i.setCategoryName(e.getCategoryNames());
                    i.setChargeUserName(e.getChargeUserNames());
                }
            });
        }
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询全部承运商列表
     *
     * @param carrierArchivesReqVo 查询参数对象
     * @return 所有承运商列表
     */
    public BaseResult<List<BpCarrierArchivesListPageVo>> findAll(BpCarrierArchivesReqVo carrierArchivesReqVo) {
        List<Long> childrenId = categoryService
                .getChildrenId(carrierArchivesReqVo.getCategoryId(), BusinessPartnerEnum.CARRIER.getValue());
        // 根据节点id查询节点下所有供货商id
        List<Long> carrierIds = carrierArchivesBaseMapper.listCarrierIdByCategoryId(childrenId);
        carrierArchivesReqVo.setCarrierIds(carrierIds);
        // 获取子节点下所有的档案数据
        carrierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpCarrierArchivesListPageVo> list = carrierArchivesBaseMapper.findList(carrierArchivesReqVo);
        return BaseResult.ofSuccess(list);
    }

    /**
     * 根据id查询承运商信息
     *
     * @param id 承运商id
     * @return 承运商信息
     */
    public BaseResult<BpCarrierArchivesExtRespVo> getById(Long id) {
        BpCarrierArchivesBase carrierArchivesBase = carrierArchivesBaseMapper.selectById(id);
        // 档案属于其它组织时按无数据处理，避免用其它组织的id查看档案
        if (isNull(carrierArchivesBase) || !Objects.equals(carrierArchivesBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }

        // 构建响应对象
        BpCarrierArchivesExtRespVo carrierArchives = new BpCarrierArchivesExtRespVo();
        // 获取承运商档案基础信息
        BeanUtils.copyProperties(carrierArchivesBase, carrierArchives);
        // 设置承运商分管人信息
        List<BpChargeUserRespVo> chargeUserList =
                chargeUserMapper.findByObjId(id, BusinessPartnerEnum.CARRIER.getValue());
        carrierArchives.setChargeUserList(chargeUserList);
        // 设置承运商分类
        List<BpCategoryCorrelationRespVo> categoryCorrelationList =
                categoryCorrelationMapper.findByObjId(id, BusinessPartnerEnum.CARRIER.getValue());
        carrierArchives.setCategoryList(categoryCorrelationList);
        // 设置承运商档案详细信息
        BpCarrierArchivesDetails carrierArchivesDetails = carrierArchivesDetailsMapper
                .selectOne(new LambdaQueryWrapper<BpCarrierArchivesDetails>()
                        .eq(BpCarrierArchivesDetails::getCarrierId, id));
        carrierArchives.setCarrierArchivesDetails(carrierArchivesDetails);
        // 根据字典表获取字典值 付款条件
        Map<String, String> paymentTermsMap = DictUtils
                .selectDictByType(DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        carrierArchives.setPaymentTerms(paymentTermsMap
                .getOrDefault(String.valueOf(carrierArchivesDetails.getPaymentClause()), StringUtils.EMPTY));
        // 附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        carrierArchives.setFileResps(fileRespList);
        return BaseResult.ofSuccess(carrierArchives);
    }

    /**
     * 根据承运商id集合获取承运商信息集合
     *
     * @param ids 承运商id集合
     * @return 承运商信息集合
     */
    public BaseResult<List<BpCarrierArchivesBase>> findByIds(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BpCarrierArchivesBase> archivesBaseList =
                carrierArchivesBaseMapper.queryBatchIds(ids, user.getOrgId(), new PermissionParamVo());
        if (CollUtil.isEmpty(archivesBaseList)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        return BaseResult.ofSuccess(archivesBaseList);
    }

    /**
     * 批量查询承运商详情
     *
     * @param ids 承运商ids
     * @return #{@link BpCarrierArchivesDetails}
     */
    public List<BpCarrierArchivesDetails> selectCarrierDetailByIds(List<Long> ids) {
        LambdaQueryWrapper<BpCarrierArchivesDetails> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BpCarrierArchivesDetails::getCarrierId, ids);
        return carrierArchivesDetailsMapper.selectList(queryWrapper);
    }

    /**
     * 承运记录列表
     *
     * @param reqVo 请求参数
     * @return 承运记录列表
     */
    public BaseResult<Page<BpCarrierRecordRespVo>> listCarrierRecord(BpCarrierRecordReqVo reqVo) {
        Page<BpCarrierRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        List<Integer> businessTypes = reqVo.getBusinessTypes();
        if (CollUtil.isNotEmpty(businessTypes) && businessTypes.contains(NumberConstants.INTEGER_ZERO)) {
            reqVo.setBusinessTypeContainSpace(Boolean.TRUE);
        }
        Page<BpCarrierRecordRespVo> iPage = carrierArchivesBaseMapper.listCarrierRecord(page, reqVo);

        return BaseResult.ofSuccess(iPage);
    }


    public BaseResult<Page<DownListVo>> settlementTypeFunnel(BpCarrierRecordReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        List<Integer> businessTypes = reqVo.getBusinessTypes();
        if (CollUtil.isNotEmpty(businessTypes) && businessTypes.contains(NumberConstants.INTEGER_ZERO)) {
            reqVo.setBusinessTypeContainSpace(Boolean.TRUE);
        }
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> iPage = carrierArchivesBaseMapper.settlementTypeFunnel(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 承运商列表
     */
    @Cacheable(cacheNames = "bp:carrier", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findRecycleBinList(BpCarrierArchivesReqVo reqVo) {
        reqVo.setStatus(BpStatusTypeEnum.RECYCLE_BIN.getVal());
        return findPageAllList(reqVo);
    }

    /**
     * 清空回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:carrier", "bp:charge", "sys:contacts"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> clearRecycleBin() {
        // 获取回收站里所有承运商id
        List<BpCarrierArchivesBase> carrierArchivesBases = carrierArchivesBaseMapper
                .selectList(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                        .eq(BpCarrierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(BpCarrierArchivesBase::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        List<Long> carrierIds = carrierArchivesBases.stream().map(BpCarrierArchivesBase::getCarrierId).toList();
        // 删除承运商档案（基础信息）
        if (CollUtil.isNotEmpty(carrierIds)) {
            carrierArchivesBaseMapper.deleteByIds(carrierIds);

            // 删除承运商附件 + 联系记录的附件
            List<Long> recordIds = bpContactRecordService.getRecordIdsByModuleIds(carrierIds);
            recordIds.addAll(carrierIds);
            fileRelatedService.deleteFileRelatedByObjIds(recordIds);

            // 删除联系记录
            bpContactRecordService.deleteByModuleIdList(carrierIds);
            // 删除银行账户
            bankAccountService.deleteByModuleIdList(carrierIds);
            // 删除承运商联系人信息
            contactService.deleteByModuleIdList(carrierIds);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 恢复回收站
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"bp:carrier", "bp:charge"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recoverRecycleBin(List<Long> ids) {
        update(new LambdaUpdateWrapper<BpCarrierArchivesBase>()
                .set(BpCarrierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                .in(BpCarrierArchivesBase::getCarrierId, ids));

        // 恢复档案和whatsapp的关联关系
        applicationEventPublisher.publishEvent(new ArchiveBatchRecoverUpsertVo(ids, BizSourceBillTypeEnum.CARRIER));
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
     * 承运商档案详情权限校验
     *
     * @param id 承运商档案id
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
        int isAuth = carrierArchivesBaseMapper.detailPermissionCheck(id, user.getOrgId(), new PermissionParamVo());
        if (NumberConstants.ONE < isAuth) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECT_NOT_PERMISSION);
        }
        return BaseResult.ofSuccess();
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
        List<BpCarrierArchivesBase> manages = this.list(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                .in(BpCarrierArchivesBase::getCarrierId, ids));
        for (BpCarrierArchivesBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCarrierCode());
            model.setObjId(info.getCarrierId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 查询承运商列表 含正常+回收站承运商
     *
     * @param reqVo 查询参数对象
     * @return 承运商列表
     */
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findPageAllList(BpCarrierArchivesReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BpCarrierArchivesListPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BpCarrierArchivesListPageVo> iPage = carrierArchivesBaseMapper.findList(page, reqVo);
        // 聚合分类名称和分管人名称
        List<BpCarrierArchivesListPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> carrierIds = records.stream().map(BpCarrierArchivesListPageVo::getCarrierId).toList();
            Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(carrierIds);
            records.forEach(i -> {
                BpJointNameExtRespVo e = joinedMap.get(i.getCarrierId());
                if (ObjectUtil.isNotNull(e)) {
                    i.setCategoryName(e.getCategoryNames());
                    i.setChargeUserName(e.getChargeUserNames());
                }
            });
        }
        return BaseResult.ofSuccess(iPage);
    }

}
