package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.bp.dao.BpDealingsArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesDetails;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpDealingsImportValidUtil;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactData;
import com.huake.erp.bp.vo.req.BpDealingsArchivesData;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.hutool.core.util.ObjectUtil.isNotNull;
import static com.huake.erp.bp.service.BpCarrierImportService.buildContactTypeFiledValue;

/**
 * 服务商导入业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Service
public class BpDealingsImportService {

    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpDealingsArchivesService dealingsArchivesService;
    @Resource
    private BpDealingsArchivesDetailsMapper dealingsArchivesDetailsMapper;
    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private BpCategoryCorrelationService categoryCorrelationService;
    /**
     * 导入校验服务
     */
    @Resource
    private BpDealingsImportValidUtil importValidUtil;
    /**
     * 用户信息服务
     */
    @Resource
    private SysUserService userService;
    /**
     * 国家信息服务
     */
    @Resource
    private SysGeographicalCountryService countryService;
    /**
     * 编码服务
     */
    @Resource
    private BatchGetCodeService batchGetCodeService;
    /**
     * 业务伙伴导入动态校验公共字段工具类
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    /**
     * 城市服务
     */
    @Resource
    private SysGeographicalAreaService areaService;
    /**
     * 联系人服务
     */
    @Resource
    private SysContactService contactService;
    /**
     * 辅助资料
     */
    @Resource
    private SysAuxiliaryService auxiliaryService;

    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> toChannel(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setClazz(BpDealingsArchivesData.class);
        importVo.setDataRowIndex(4);
        importVo.setSheetNo(0);
        List<BpDealingsArchivesData> dataList = ExcelImportUtil.read(file, importVo, importValidUtil, response);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }

        List<BpArchivesContactData> contactDataList = dynamicCheckUtil.getArchivesContactData(file, response);
        if (ObjectUtil.isNull(contactDataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_ABNORMAL);
        }
        StringBuilder msg = new StringBuilder();
        BaseResult<Object> validResult = validData(dataList, msg);
        if (!validResult.isSuccess()) {
            return validResult;
        }

        // 持久化基础信息
        Map<String, Long> dealingsMap = persistenceDealingsBaseInfo(dataList);

        // 联系人关联编码校验
        validContactDealingsCode(contactDataList, dataList, dealingsMap);
        return BaseResult.ofSuccess();
    }

    private void validContactDealingsCode(List<BpArchivesContactData> contactDataList,
                                          List<BpDealingsArchivesData> dataList,
                                          Map<String, Long> dealingsMap) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isNotEmpty(contactDataList)) {
            List<String> dealingsCodeList = dataList.stream().map(BpDealingsArchivesData::getDealingsCode).toList();
            List<String> distinctDealingsCodeList = CollUtil.distinct(dealingsCodeList);
            Set<String> contactDealingsCodeList = contactDataList.stream()
                    .map(BpArchivesContactData::getArchivesCode).collect(Collectors.toSet());
            List<BpDealingsArchivesBase> dealingsArchivesBaseList =
                    dealingsArchivesService.list(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                            .eq(BpDealingsArchivesBase::getOrgId, user.getOrgId())
                            .in(BpDealingsArchivesBase::getDealingsCode, contactDealingsCodeList));
            Set<String> sysDealingsCodeList = dealingsArchivesBaseList.stream()
                    .map(BpDealingsArchivesBase::getDealingsCode).collect(Collectors.toSet());
            distinctDealingsCodeList.addAll(sysDealingsCodeList);
            List<String> nonexistentDealingsCode =
                    CollUtil.subtractToList(contactDealingsCodeList, distinctDealingsCodeList);
            if (CollUtil.isNotEmpty(nonexistentDealingsCode)) {
                throw new ServiceException(BpErrorCode.E40033, nonexistentDealingsCode);
            } else {
                if (CollUtil.isNotEmpty(dealingsArchivesBaseList)) {
                    dealingsMap = dealingsArchivesBaseList.stream().collect(Collectors
                            .toMap(BpDealingsArchivesBase::getDealingsCode, BpDealingsArchivesBase::getDealingsId));
                }
                Map<String, MAuxiliary> mAuxiliaryMap = auxiliaryService.getContactAuxMap();
                // 持久化联系人信息
                List<SysContact> contactList = new ArrayList<>();
                List<ContactTypeFiledValue> filedValueList = new ArrayList<>();
                // 持久化供货商联系人信息
                Map<String, List<BpArchivesContactData>> contactDataMap = contactDataList.stream().collect(Collectors.groupingBy(BpArchivesContactData::getArchivesCode));
                for (Map.Entry<String, List<BpArchivesContactData>> entry : contactDataMap.entrySet()) {
                    List<BpArchivesContactData> contactDatas = entry.getValue();
                    for (int i = 0; i < contactDatas.size(); i++) {
                        BpArchivesContactData bpArchivesContactData = contactDatas.get(i);
                        SysContact contact = new SysContact();
                        BeanUtils.copyProperties(bpArchivesContactData, contact);
                        long contactId = IdWorker.getId();
                        contact.setContactId(contactId);
                        contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
                        contact.setOrgId(user.getOrgId());
                        contact.setModuleId(dealingsMap.get(bpArchivesContactData.getArchivesCode()));
                        contact.setModuleName(ModuleConstants.DEALING_COMPANY);
                        if ("男".equals(bpArchivesContactData.getSex())) {
                            contact.setSex("0");
                        } else if ("女".equals(bpArchivesContactData.getSex())) {
                            contact.setSex("1");
                        }
                        contact.setIsDefault(i == 0 ? 0 : 1);
                        List<ContactTypeFiledValue> contactTypeFiledValues = new LinkedList<>();

                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getTelephone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getTelephone(), mAuxiliaryMap.get(ContactTypeCodeConstants.LANDLINE_PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getPhone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getPhone(), mAuxiliaryMap.get(ContactTypeCodeConstants.PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getAlternatePhone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getAlternatePhone(), mAuxiliaryMap.get(ContactTypeCodeConstants.WORK_PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getWechat())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getWechat(), mAuxiliaryMap.get(ContactTypeCodeConstants.WECHAT), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getQq())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getQq(), mAuxiliaryMap.get(ContactTypeCodeConstants.QQ), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getDingTalk())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getDingTalk(), mAuxiliaryMap.get(ContactTypeCodeConstants.DING_TALK), contactId, user, contactTypeFiledValues);
                        }
                        contactList.add(contact);
                        if (CollUtil.isNotEmpty(contactTypeFiledValues)) {
                            filedValueList.addAll(contactTypeFiledValues);
                        }
                    }
                }
                if (CollUtil.isNotEmpty(contactList)) {
                    contactService.getBaseMapper().insertBatch(contactList);
                }
                if (CollUtil.isNotEmpty(filedValueList)) {
                    contactTypeFiledValueService.getBaseMapper().insertBatch(filedValueList);
                }
            }
        }
    }

    public Map<String, Long> persistenceDealingsBaseInfo(List<BpDealingsArchivesData> dataList) {
        List<BpDealingsArchivesBase> archivesBases = new LinkedList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        dataList.forEach(i -> {
            BpDealingsArchivesBase archivesBase = new BpDealingsArchivesBase();
            BpDealingsArchivesDetails archivesDetails = new BpDealingsArchivesDetails();
            BeanUtils.copyProperties(i, archivesBase);
            BeanUtils.copyProperties(i, archivesDetails);
            archivesBase.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            archivesBase.setDealingsLevel(Integer.valueOf(i.getLevelName()));
            archivesBase.setOrgId(user.getOrgId());
            dealingsArchivesService.save(archivesBase);
            archivesDetails.setDealingsId(archivesBase.getDealingsId());
            dealingsArchivesDetailsMapper.insert(archivesDetails);
            // 添加分管人关联信息
            chargeUserService.insertChargeUser(i.getChargeUserIds(), archivesBase.getDealingsId(),
                    BusinessPartnerEnum.DEALINGS.getValue());
            // 添加分类关联信息
            categoryCorrelationService.insertBatch(i.getCategoryIds(), archivesBase.getDealingsId(),
                    BusinessPartnerEnum.DEALINGS.getValue());
            archivesBases.add(archivesBase);
        });
        // 自定义编码
        List<BpDealingsArchivesBase> withCodeSpuList = archivesBases.stream().filter(v -> CharSequenceUtil.isNotBlank(v.getDealingsCode())).collect(Collectors.toList());
        // 无自定义编码 需要系统生成编码的
        List<BpDealingsArchivesBase> withOutCodeSpuList = archivesBases.stream().filter(v -> CharSequenceUtil.isBlank(v.getDealingsCode())).collect(Collectors.toList());

        if (CollUtil.isNotEmpty(withOutCodeSpuList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (BpDealingsArchivesBase archivesBase : withOutCodeSpuList) {
                Long dealingsId = archivesBase.getDealingsId();
                if (billIds.contains(dealingsId)) {
                    continue;
                }
                billIds.add(dealingsId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(dealingsId);
                billIdAndBillCodes.add(bill);
            }
            // 填充服务商编码
            BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.CORRESPONDENCE_UNITS, BizSourceBillTypeEnum.CORRESPONDENT,
                    user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
            Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
            Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
            for (BpDealingsArchivesBase archivesBase : withOutCodeSpuList) {
                archivesBase.setDealingsCode(billCodeMap.get(archivesBase.getDealingsId()));
            }
        }
        withCodeSpuList.addAll(withOutCodeSpuList);
        return withCodeSpuList.stream()
                .collect(Collectors.toMap(BpDealingsArchivesBase::getDealingsCode,
                        BpDealingsArchivesBase::getDealingsId));
    }

    /**
     * 校验导入数据
     *
     * @param dataList 导入数据
     */
    private BaseResult<Object> validData(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        // 校验重名
        if (validDealingsName(dataList, msg)) {
            return BaseResult.ofFail(BpErrorCode.ASSOCIATED_ENTITY_NAME_IS_DUPLICATED);
        }

        // 校验编码
        if (validDealingsCode(dataList, msg)) {
            return BaseResult.ofFail(BpErrorCode.ASSOCIATED_ENTITY_CODE_IS_DUPLICATED);
        }

        // 校验并处理分管人信息
        String s = validChargeUser(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.PERSON_IN_CHARGE_INFORMATION_IS_INCORRECT, s);
        }

        // 校验并处理供货商分类信息
        String s1 = validCategory(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s1)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CLASSIFICATION_INFORMATION_IS_INCORRECT, s1);
        }

        // 校验创建人
        String s2 = validCreateUser(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s2)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CREATOR_INFORMATION_IS_INCORRECT, s2);
        }

        // 校验地理区域
        String s3 = validRegion(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s3)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.GEOGRAPHICAL_REGION_VERIFICATION_DOES_NOT_MATCH, s3);
        }

        // 国家校验
        String s4 = validCountry(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s4)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.COUNTRY_INFORMATION_IS_INCORRECT, s4);
        }

        // 省州校验
        String s5 = validProvince(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s5)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.PROVINCE_STATE_INFORMATION_IS_INCORRECT, s5);
        }

        // 城市校验
        String s6 = validCity(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s6)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CITY_INFORMATION_IS_INCORRECT, s6);
        }

        return BaseResult.ofSuccess();
    }

    private String validRegion(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        Map<String, Long> regionMap = areaService.continents().stream()
                .collect(Collectors.toMap(DownListVo::getValue, DownListVo::getId));
        for (BpDealingsArchivesData i : dataList) {
            Long regionId = regionMap.get(i.getRegion());
            if (isNotNull(regionId)) {
                i.setRegion(regionId.toString());
            } else {
                msg.append("以下地理区域校验不匹配：").append(i.getRegion()).append(";");
                return i.getRegion();
            }
        }
        return null;
    }

    private String validCity(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        Set<String> importCityNameList = dataList.stream().map(BpDealingsArchivesData::getCityName).filter(ObjectUtil::isNotNull)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(importCityNameList)) {
            List<SysGeographicalArea> areaList = areaService.list(new LambdaQueryWrapper<SysGeographicalArea>()
                    .in(SysGeographicalArea::getCname, importCityNameList));
            Set<String> cityNameList = areaList.stream().map(SysGeographicalArea::getCname).collect(Collectors.toSet());
            List<String> nonexistentCityNameList = CollUtil.subtractToList(importCityNameList, cityNameList);
            if (CollUtil.isNotEmpty(nonexistentCityNameList)) {
                msg.append("以下城市信息有误：").append(String.join(",", nonexistentCityNameList)).append(";");
                return String.join(",", nonexistentCityNameList);
            } else {
                dataList.forEach(i -> areaList.forEach(e -> {
                    if (CharSequenceUtil.isNotBlank(i.getCityName()) && i.getCityName().equals(e.getCname())) {
                        i.setCityId(e.getId());
                    }
                }));
            }
        }
        return null;
    }

    private String validProvince(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        Set<String> importProvinceNameList = dataList.stream().map(BpDealingsArchivesData::getProvinceName)
                .collect(Collectors.toSet());
        List<DownListVo> provinceList = countryService.getBaseMapper().listProvince(importProvinceNameList);
        Set<String> provinceNameList = provinceList.stream().map(DownListVo::getValue).collect(Collectors.toSet());
        List<String> nonexistentProvinceNameList = CollUtil.subtractToList(importProvinceNameList, provinceNameList);
        if (CollUtil.isNotEmpty(nonexistentProvinceNameList)) {
            msg.append("以下省州信息有误：").append(String.join(",", nonexistentProvinceNameList)).append(";");
            return String.join(",", nonexistentProvinceNameList);
        } else {
            dataList.forEach(i -> provinceList.forEach(e -> {
                if (i.getProvinceName().equals(e.getValue())) {
                    i.setProvinceId(e.getId());
                }
            }));
        }
        return null;
    }

    private String validCountry(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        Set<String> importCountryNameList = dataList.stream().map(BpDealingsArchivesData::getCountryName)
                .collect(Collectors.toSet());
        List<SysGeographicalCountry> countryList = countryService.list(new LambdaQueryWrapper<SysGeographicalCountry>()
                .in(SysGeographicalCountry::getCname, importCountryNameList));
        Set<String> countryNameList = countryList.stream().map(SysGeographicalCountry::getCname)
                .collect(Collectors.toSet());
        List<String> nonexistentCountryNameList = CollUtil.subtractToList(importCountryNameList, countryNameList);
        if (CollUtil.isNotEmpty(nonexistentCountryNameList)) {
            msg.append("以下国家信息有误：").append(String.join(",", nonexistentCountryNameList)).append(";");
            return String.join(",", nonexistentCountryNameList);
        } else {
            dataList.forEach(i -> countryList.forEach(e -> {
                if (i.getCountryName().equals(e.getCname())) {
                    i.setCountryId(e.getId());
                }
            }));
        }
        return null;
    }

    private String validCreateUser(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        List<String> importCreateUserCodeList = dataList.stream().map(BpDealingsArchivesData::getCreateCode).toList();
        List<SysUser> sysUserList = userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(SysUser::getUserCode, importCreateUserCodeList));
        List<String> sysUserCodeList = sysUserList.stream().map(SysUser::getUserCode).toList();
        List<String> nonexistentCreateUserCodes = CollUtil.subtractToList(importCreateUserCodeList, sysUserCodeList);
        if (CollUtil.isNotEmpty(nonexistentCreateUserCodes)) {
            msg.append("以下创建人信息有误：")
                    .append(String.join(",", nonexistentCreateUserCodes))
                    .append(";");
            return String.join(",", nonexistentCreateUserCodes);
        } else {
            dataList.forEach(i -> {
                for (SysUser sysUser : sysUserList) {
                    if (i.getCreateCode().equals(sysUser.getUserCode())) {
                        i.setCreateBy(sysUser.getUserId());
                        i.setCreateName(sysUser.getRealName());
                    }
                }
            });
        }
        return null;
    }

    /**
     * 校验导入分类信息
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否成功
     */
    private String validCategory(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        List<String> categoryCodeList = dataList.stream().map(BpDealingsArchivesData::getCategoryCode).toList();
        List<String> importCategoryCodeList = new LinkedList<>();
        for (String e : categoryCodeList) {
            importCategoryCodeList.addAll(Arrays.asList(e.split(",")));
        }
        List<BpCategory> categoryList = categoryService.list(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpCategory::getCategoryCode, importCategoryCodeList));
        List<String> categoryCodes = categoryList.stream().map(BpCategory::getCategoryCode).toList();
        List<String> nonexistentCategoryCode = CollUtil.subtractToList(importCategoryCodeList, categoryCodes);
        if (CollUtil.isNotEmpty(nonexistentCategoryCode)) {
            msg.append("以下分类信息有误：")
                    .append(String.join(",", nonexistentCategoryCode))
                    .append(";");
            return String.join(",", nonexistentCategoryCode);
        } else {
            dataList.forEach(i -> {
                List<Long> categoryIds = new LinkedList<>();
                List<String> categoryCode = Arrays.stream(i.getCategoryCode().split(",")).toList();
                for (BpCategory e : categoryList) {
                    if (categoryCode.contains(e.getCategoryCode())) {
                        categoryIds.add(e.getCategoryId());
                    }
                }
                i.setCategoryIds(categoryIds);
            });
        }
        return null;
    }

    /**
     * 校验导入分管人信息
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否成功
     */
    private String validChargeUser(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        List<String> chargeUserCodeList = dataList.stream().map(BpDealingsArchivesData::getChargeUserCode).toList();
        List<String> importUserCodeList = new LinkedList<>();
        for (String e : chargeUserCodeList) {
            importUserCodeList.addAll(Arrays.asList(e.split(",")));
        }
        List<SysUser> sysUserList = userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(SysUser::getUserCode, importUserCodeList));
        List<String> sysUserCodeList = sysUserList.stream().map(SysUser::getUserCode).toList();
        List<String> nonexistentUserCode = CollUtil.subtractToList(importUserCodeList, sysUserCodeList);
        // 如果集合不为空，则有系统中不存在的用户编码
        if (CollUtil.isNotEmpty(nonexistentUserCode)) {
            // 拼接错误信息
            msg.append("以下分管人信息有误：")
                    .append(String.join(",", nonexistentUserCode))
                    .append(";");
            return String.join(",", nonexistentUserCode);
        } else {
            dataList.forEach(i -> {
                List<Long> userIds = new LinkedList<>();
                List<String> userCode = Arrays.stream(i.getChargeUserCode().split(",")).toList();
                for (SysUser user : sysUserList) {
                    if (userCode.contains(user.getUserCode())) {
                        userIds.add(user.getUserId());
                    }
                }
                i.setChargeUserIds(userIds);
            });
        }
        return null;
    }

    private boolean validDealingsCode(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        List<String> dealingsCodeList = dataList.stream().map(BpDealingsArchivesData::getDealingsCode)
                .filter(ObjectUtil::isNotNull).toList();
        if (CollUtil.isEmpty(dealingsCodeList)) {
            return false;
        }
        List<String> distinctDealingsCodeList = CollUtil.distinct(dealingsCodeList);
        if (dealingsCodeList.size() != distinctDealingsCodeList.size()) {
            msg.append("服务商编码重复！");
            return true;
        }
        long dealingsCount = dealingsArchivesService.count(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                .eq(BpDealingsArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpDealingsArchivesBase::getDealingsCode, dealingsCodeList));
        if (dealingsCount != NumberConstants.LONG_ZERO) {
            msg.append("服务商编码重复！");
            return true;
        }
        return false;
    }

    private boolean validDealingsName(List<BpDealingsArchivesData> dataList, StringBuilder msg) {
        List<String> dealingsNameList = dataList.stream().map(BpDealingsArchivesData::getDealingsName).toList();
        List<String> distinctDealingsNameList = CollUtil.distinct(dealingsNameList);
        if (dealingsNameList.size() != distinctDealingsNameList.size()) {
            msg.append("服务商名称重复！");
            return true;
        }
        long dealingsCount = dealingsArchivesService.count(new LambdaQueryWrapper<BpDealingsArchivesBase>()
                .eq(BpDealingsArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpDealingsArchivesBase::getDealingsName, dealingsNameList));
        if (dealingsCount != NumberConstants.LONG_ZERO) {
            msg.append("服务商名称重复！");
            return true;
        }
        return false;
    }
}
