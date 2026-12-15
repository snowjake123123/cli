package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserAuthScopeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 权限数据校验
 *
 * @author heyangyang
 * @since 2026-01-12
 */
@Service
public class InqSaleInquiryPermissionService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> {

    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;


    /**
     * 根据id查询权限信息
     *
     * @param inquiryId 询价单id
     * @return 权限信息
     */
    public InqSaleInquiry getInqSaleInquiryById(Long inquiryId) {
        InqSaleInquiry inqSaleInquiry = baseMapper.getById(inquiryId);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (Objects.isNull(inqSaleInquiry) || !Objects.equals(user.getOrgId(), inqSaleInquiry.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92000);
        }
        // 校验权限
        dataScopeCheck(Collections.singletonList(inqSaleInquiry), user);
        return inqSaleInquiry;
    }

    /**
     * 根据id查询权限信息
     *
     * @param inquiryIdList 询价单id
     * @return 权限信息
     */
    public List<InqSaleInquiry> getInqSaleInquiryByIds(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            throw new ServiceException(InqErrorCode.E92070);
        }
        List<InqSaleInquiry> inqSaleInquiryList = listByIds(inquiryIdList);
        SecurityUserInfo user = SecurityUtil.getUser();

        // 检查是否所有请求的询价单都存在
        if (!Objects.equals(inquiryIdList.size(), inqSaleInquiryList.size())) {
            throw new ServiceException(InqErrorCode.E92070);
        }

        // 检查是否所有询价单都属于当前用户的组织
        if (inqSaleInquiryList.stream().anyMatch(inqSaleInquiry -> !Objects.equals(inqSaleInquiry.getOrgId(), user.getOrgId()))) {
            throw new ServiceException(InqErrorCode.E92070);
        }

        // 校验权限
        dataScopeCheck(inqSaleInquiryList, user);
        return inqSaleInquiryList;
    }

    /**
     * 根据销售询价单产品id查询数据
     *
     * @param inquiryProductId 询价单产品id
     * @return 询价单信息
     */
    public InqSaleInquiryProductSpu getInqSaleInquiryProductById(Long inquiryProductId) {
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryProductSpuService.getById(inquiryProductId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(inqSaleInquiryProductSpu) || !Objects.equals(user.getOrgId(), inqSaleInquiryProductSpu.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92071);
        }
        if (Objects.equals(inqSaleInquiryProductSpu.getIsQuoted(), 2)) {
            throw new ServiceException(InqErrorCode.E92071);
        }
        getInqSaleInquiryById(inqSaleInquiryProductSpu.getSaleInquiryId());
        return inqSaleInquiryProductSpu;
    }

    /**
     * 根据销售询价单产品id查询数据
     *
     * @param inquiryProductIdList 询价单产品id
     * @return 询价单信息
     */
    public List<InqSaleInquiryProductSpu> getInqSaleInquiryProductByIdList(List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(inquiryProductIdList)) {
            throw new ServiceException(InqErrorCode.E92071);
        }
        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList = inqSaleInquiryProductSpuService.listByIds(inquiryProductIdList);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(inqSaleInquiryProductSpuList) || !Objects.equals(inquiryProductIdList.size(), inqSaleInquiryProductSpuList.size())) {
            throw new ServiceException(InqErrorCode.E92071);
        }
        if (inqSaleInquiryProductSpuList.stream().anyMatch(spu -> Objects.equals(spu.getIsQuoted(), 2))) {
            throw new ServiceException(InqErrorCode.E92071);
        }
        Map<Long, List<InqSaleInquiryProductSpu>> inquiryIdMap = inqSaleInquiryProductSpuList.stream().collect(Collectors.groupingBy(InqSaleInquiryProductSpu::getSaleInquiryId));
        InqSaleInquiryProductSpu inquiryProductSpu = inqSaleInquiryProductSpuList.stream().findFirst().orElse(null);
        if (inquiryIdMap.isEmpty() || !Objects.equals(inquiryProductSpu.getOrgId(), user.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92077);
        }
        getInqSaleInquiryById(inquiryProductSpu.getSaleInquiryId());
        return inqSaleInquiryProductSpuList;
    }

    /**
     * 根据销售询价单产品数量id查询数据
     *
     * @param id 询价单产品数量id
     * @return 询价单信息
     */
    public InqSaleInquiryPdCount getInqSaleInquiryPdCountById(Long id) {
        InqSaleInquiryPdCount inqSaleInquiryPdCount = inqSaleInquiryPdCountService.getById(id);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(inqSaleInquiryPdCount) || !Objects.equals(user.getOrgId(), inqSaleInquiryPdCount.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92076);
        }
        getInqSaleInquiryById(inqSaleInquiryPdCount.getInquiryId());
        return inqSaleInquiryPdCount;
    }

    /**
     * 根据销售询价单产品数量id查询数据
     *
     * @param idList 询价单id
     */
    public List<InqSaleInquiryPdCount> getInqSaleInquiryPdCountByIdList(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(InqErrorCode.E92076);
        }
        List<InqSaleInquiryPdCount> inqSaleInquiryPdCountList = inqSaleInquiryPdCountService.listByIds(idList);
        if (CollUtil.isEmpty(inqSaleInquiryPdCountList) || !Objects.equals(idList.size(), inqSaleInquiryPdCountList.size())) {
            throw new ServiceException(InqErrorCode.E92076);
        }
        Map<Long, List<InqSaleInquiryPdCount>> productIdMap = inqSaleInquiryPdCountList.stream().collect(Collectors.groupingBy(InqSaleInquiryPdCount::getInquiryProductId));
        SecurityUserInfo user = SecurityUtil.getUser();
        InqSaleInquiryPdCount inqSaleInquiryPdCount = inqSaleInquiryPdCountList.stream().findFirst().orElse(null);
        if (productIdMap.isEmpty() || !Objects.equals(inqSaleInquiryPdCount.getOrgId(), user.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92077);
        }
        getInqSaleInquiryById(inqSaleInquiryPdCount.getInquiryId());
        return inqSaleInquiryPdCountList;
    }

    /**
     * 获取采购报价单信息
     *
     * @param id 采购报价单id
     */
    public void getInqPurProductQuoteById(Long id) {
        InqSaleInquiry inqSaleInquiry = getInqSaleInquiryQuoteId(id);
        getInqSaleInquiryById(inqSaleInquiry.getInquiryId());
    }

    public InqSaleInquiry getInqSaleInquiryQuoteId(Long id) {
        InqPurInquiryProductQuotation inqPurInquiryProductQuotation = inqPurInquiryProductQuotationService.getById(id);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(inqPurInquiryProductQuotation) || !Objects.equals(user.getOrgId(), inqPurInquiryProductQuotation.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92076);
        }
        LambdaQueryWrapper<InqSaleInquiry> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(InqSaleInquiry::getPurInquiryId, inqPurInquiryProductQuotation.getInquiryId());
        InqSaleInquiry inqSaleInquiry = getOne(queryWrapper);
        if (Objects.isNull(inqSaleInquiry)) {
            throw new ServiceException(InqErrorCode.E92000);
        }
        return inqSaleInquiry;
    }

    /**
     * 询价单编辑权限校验
     *
     * @param id 询价单id
     */
    public void checkEditInquiryById(Long id) {
        InqSaleInquiry inqSaleInquiry = getById(id);
        if (Objects.isNull(inqSaleInquiry)) {
            throw new ServiceException(InqErrorCode.E92000);
        }

        if (Objects.nonNull(inqSaleInquiry) && Objects.equals(inqSaleInquiry.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92078);
        }

        // 校验是否迁移后的数据
        if (Objects.equals(inqSaleInquiry.getSource(), 2)) {
            throw new ServiceException(InqErrorCode.E92072);
        }
    }

    /**
     * 产品数量编辑权限校验
     *
     * @param id 询价单产品id
     */
    public void checkInqSaleInquiryProductById(Long id) {
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryProductSpuService.getById(id);
        if (Objects.nonNull(inqSaleInquiryProductSpu)) {
            checkEditInquiryById(inqSaleInquiryProductSpu.getSaleInquiryId());
        }
    }

    /**
     * 产品数量信息编辑权限校验
     *
     * @param id 询价单产品数量id
     */
    public void checkInqSaleInquiryPdCountById(Long id) {
        InqSaleInquiryPdCount inqSaleInquiryPdCount = inqSaleInquiryPdCountService.getById(id);
        if (Objects.nonNull(inqSaleInquiryPdCount)) {
            checkEditInquiryById(inqSaleInquiryPdCount.getInquiryId());
        }
    }

    /**
     * 采购报价单信息编辑权限校验
     *
     * @param id 采购报价单id
     */
    public void checkInqPurProductQuoteById(Long id) {
        InqSaleInquiry inqSaleInquiry = getInqSaleInquiryQuoteId(id);
        checkEditInquiryById(inqSaleInquiry.getInquiryId());
    }

    /**
     * 数据权限校验
     *
     * @param inqSaleInquiryList 询价单信息
     * @param user               用户信息
     */
    private void dataScopeCheck(List<InqSaleInquiry> inqSaleInquiryList, SecurityUserInfo user) {
        if (user.isOrgGeneralManager()) {
            return;
        }

        // 检查用户是否是创建者或准备人
        boolean isCreatorOrPreparer = inqSaleInquiryList.stream()
                .allMatch(inqSaleInquiry -> Arrays.asList(inqSaleInquiry.getCreateBy(), inqSaleInquiry.getPreparedBy())
                        .contains(user.getUserId()));

        if (isCreatorOrPreparer) {
            return;
        }

        // 检查用户是否是上级领导
        Set<Long> userIds = sysUserAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        boolean isLeader = inqSaleInquiryList.stream()
                .allMatch(inqSaleInquiry -> userIds.contains(inqSaleInquiry.getCreateBy()) || userIds.contains(inqSaleInquiry.getPreparedBy()));

        if (isLeader) {
            return;
        }

        throw new ServiceException(InqErrorCode.E92073);
    }

}
