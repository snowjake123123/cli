package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpArchivesChatMapper;
import com.huake.erp.bp.dao.BpCarrierArchivesBaseMapper;
import com.huake.erp.bp.dao.BpDealingsArchivesBaseMapper;
import com.huake.erp.bp.dao.BpSupplierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpArchivesChatPageReqVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesChatPageVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;


/**
 * @author jiangzc
 * @since 2025-12-03
 */
@Service
public class BpArchivesChatService {

    @Resource
    private BpArchivesChatMapper bpArchivesChatMapper;
    @Resource
    private BpCommonService commonService;

    @Resource
    private BpSupplierArchivesBaseMapper supplierArchivesBaseMapper;

    @Resource
    private BpCarrierArchivesBaseMapper carrierArchivesBaseMapper;

    @Resource
    private BpDealingsArchivesBaseMapper dealingsArchivesBaseMapper;

    public BaseResult<Page<BpArchivesChatPageVo>> supplierPage(BpArchivesChatPageReqVo reqVo) {
        Page<BpArchivesChatPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        reqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        if (ObjectUtil.isNull(reqVo.getChangeUserIsNull())) {
            reqVo.setChangeUserIsNull(Boolean.FALSE);
        }

        Page<BpArchivesChatPageVo> archivesList = bpArchivesChatMapper.supplierPage(page, reqVo);
        List<BpArchivesChatPageVo> records = archivesList.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(archivesList);
        }
        // 处理分类名称与分管人名称
        List<Long> supplierIds = records.stream().map(BpArchivesChatPageVo::getId).toList();
        Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(supplierIds);
        for (BpArchivesChatPageVo record : records) {
            if (CollUtil.isNotEmpty(joinedMap)) {
                BpJointNameExtRespVo e = joinedMap.get(record.getId());
                if (ObjectUtil.isNotNull(e)) {
                    record.setCategoryNameStr(e.getCategoryNames());
                    record.setChargeUserNameStr(e.getChargeUserNames());
                }
            }
        }
        return BaseResult.ofSuccess(archivesList);
    }

    public BaseResult<Page<SysUser>> supplierChangeUserFunnel(BpArchivesChatPageReqVo reqVo) {
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        reqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());

        return BaseResult.ofSuccess(bpArchivesChatMapper.supplierChangeUserFunnel(page, reqVo));
    }

    public BaseResult<Page<BpCategory>> supplierCategoryFunnel(BpArchivesChatPageReqVo reqVo) {
        Page<BpCategory> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        reqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());

        return BaseResult.ofSuccess(bpArchivesChatMapper.supplierCategoryFunnel(page, reqVo));
    }

    public BaseResult<String> supplierPermissionCheck(Long supplierId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
        }
        // 当前用户有该供货商的数据权限，则展示
        List<CurrUserMenuRespVo> menuList = SecurityUtil.getUser().getMenuList();
        if (menuList.stream().anyMatch(menu -> StrUtil.equals(menu.getPermission(), PermissionPrefixConstants.BP_SUPPLIER_LIST))) {
            BpSupplierArchivesReqVo supplierArchivesReqVo = new BpSupplierArchivesReqVo();
            supplierArchivesReqVo.setSupplierIds(Collections.singletonList(supplierId));
            supplierArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            supplierArchivesReqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
            supplierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            List<BpSupplierArchivesListPageVo> suppliers = supplierArchivesBaseMapper.findList(supplierArchivesReqVo);
            if (CollUtil.isNotEmpty(suppliers)) {
                return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
            } else {
                Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(Collections.singletonList(supplierId));
                BpJointNameExtRespVo respVo = joinedMap.get(supplierId);
                return BaseResult.ofSuccess("该" + BizSourceBillTypeEnum.SUPPLIER.getDesc() + "负责人是【" + respVo.getChargeUserNames() + "】，您无权限查看，请联系负责人或管理员进行授权。");
            }
        }
        return BaseResult.ofSuccess("没有供货商的权限，请联系管理员授权。");
    }

    public BaseResult<Page<BpArchivesChatPageVo>> carrierPage(BpArchivesChatPageReqVo reqVo) {

        Page<BpArchivesChatPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 获取子节点下所有的档案数据
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        Page<BpArchivesChatPageVo> archivesList = bpArchivesChatMapper.carrierPage(page, reqVo);
        List<BpArchivesChatPageVo> records = archivesList.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(archivesList);
        }
        // 聚合分类名称和分管人名称
        List<Long> carrierIds = records.stream().map(BpArchivesChatPageVo::getId).toList();
        Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(carrierIds);
        records.forEach(i -> {
            BpJointNameExtRespVo e = joinedMap.get(i.getId());
            if (ObjectUtil.isNotNull(e)) {
                i.setCategoryNameStr(e.getCategoryNames());
                i.setChargeUserNameStr(e.getChargeUserNames());
            }
        });
        return BaseResult.ofSuccess(archivesList);
    }

    public BaseResult<Page<SysUser>> carrierChangeUserFunnel(BpArchivesChatPageReqVo reqVo) {

        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        return BaseResult.ofSuccess(bpArchivesChatMapper.carrierChangeUserFunnel(page, reqVo));
    }

    public BaseResult<Page<BpCategory>> carrierCategoryFunnel(BpArchivesChatPageReqVo reqVo) {
        Page<BpCategory> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());

        return BaseResult.ofSuccess(bpArchivesChatMapper.carrierCategoryFunnel(page, reqVo));
    }

    public BaseResult<String> carrierPermissionCheck(Long carrierId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
        }
        // 当前用户有该客户的数据权限，则展示
        List<CurrUserMenuRespVo> menuList = SecurityUtil.getUser().getMenuList();
        if (menuList.stream().anyMatch(menu -> StrUtil.equals(menu.getPermission(), PermissionPrefixConstants.BP_CARRIER_LIST))) {
            BpCarrierArchivesReqVo carrierArchivesReqVo = new BpCarrierArchivesReqVo();
            carrierArchivesReqVo.setCarrierIds(Collections.singletonList(carrierId));
            carrierArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            carrierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            List<BpCarrierArchivesListPageVo> all = carrierArchivesBaseMapper.findList(carrierArchivesReqVo);
            if (CollUtil.isNotEmpty(all)) {
                return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
            } else {
                Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(Collections.singletonList(carrierId));
                BpJointNameExtRespVo respVo = joinedMap.get(carrierId);
                return BaseResult.ofSuccess("该" + BizSourceBillTypeEnum.CARRIER.getDesc() + "负责人是【" + respVo.getChargeUserNames() + "】，您无权限查看，请联系负责人或管理员进行授权。");
            }

        }
        return BaseResult.ofSuccess("没有承运商的权限，请联系管理员授权。");
    }

    public BaseResult<Page<BpArchivesChatPageVo>> dealingsPage(BpArchivesChatPageReqVo reqVo) {
        Page<BpArchivesChatPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取子节点下所有的档案数据
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        Page<BpArchivesChatPageVo> archivesList = bpArchivesChatMapper.dealingsPage(page, reqVo);
        List<BpArchivesChatPageVo> records = archivesList.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(archivesList);
        }
        // 聚合分类名称和分管人名称
        List<Long> carrierIds = records.stream().map(BpArchivesChatPageVo::getId).toList();
        Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(carrierIds);
        records.forEach(i -> {
            BpJointNameExtRespVo e = joinedMap.get(i.getId());
            if (ObjectUtil.isNotNull(e)) {
                i.setCategoryNameStr(e.getCategoryNames());
                i.setChargeUserNameStr(e.getChargeUserNames());
            }
        });
        return BaseResult.ofSuccess(archivesList);
    }

    public BaseResult<Page<SysUser>> dealingsChangeUserFunnel(BpArchivesChatPageReqVo reqVo) {
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        return BaseResult.ofSuccess(bpArchivesChatMapper.dealingsChangeUserFunnel(page, reqVo));
    }

    public BaseResult<Page<BpCategory>> dealingsCategoryFunnel(BpArchivesChatPageReqVo reqVo) {
        Page<BpCategory> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());

        return BaseResult.ofSuccess(bpArchivesChatMapper.dealingsCategoryFunnel(page, reqVo));
    }

    public BaseResult<String> dealingsPermissionCheck(Long dealingsId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
        }
        List<CurrUserMenuRespVo> menuList = SecurityUtil.getUser().getMenuList();
        if (menuList.stream().anyMatch(menu -> StrUtil.equals(menu.getPermission(), PermissionPrefixConstants.BP_DEALINGS_LIST))) {
            BpDealingsArchivesReqVo dealingsArchivesReqVo = new BpDealingsArchivesReqVo();
            dealingsArchivesReqVo.setDealingsIds(Collections.singletonList(dealingsId));
            dealingsArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            dealingsArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            List<BpDealingsArchivesListPageVo> result = dealingsArchivesBaseMapper.findList(dealingsArchivesReqVo);
            if (CollUtil.isNotEmpty(result)) {
                return BaseResult.ofSuccess(CharSequenceUtil.EMPTY);
            } else {
                Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(Collections.singletonList(dealingsId));
                BpJointNameExtRespVo respVo = joinedMap.get(dealingsId);
                return BaseResult.ofSuccess("该服务商负责人是【" + respVo.getChargeUserNames() + "】，您无权限查看，请联系负责人或管理员进行授权。");
            }
        }
        return BaseResult.ofSuccess("没有服务商的权限，请联系管理员授权。");
    }
}
