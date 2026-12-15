package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdShoppingCartMapper;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdShoppingCart;
import com.huake.erp.product.vo.req.PdShoppingCartAddReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartPageReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartQuantityReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartRemarkReqVo;
import com.huake.erp.product.vo.resp.PdShoppingCartCountRespVo;
import com.huake.erp.product.vo.resp.PdShoppingCartRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 扫码购物车 Service 实现类
 *
 * @author erp
 * @since 2024-03-09
 */
@Slf4j
@Service
public class PdShoppingCartService extends ServiceImpl<PdShoppingCartMapper, PdShoppingCart> {

    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    /**
     * 购物车最大商品数量限制
     */
    private static final int MAX_CART_ITEMS = 500;

    /**
     * 扫码添加商品到购物车
     *
     * @param reqVo 扫码内容
     * @return 添加后的购物车数量
     */
    @Transactional(rollbackFor = Exception.class)
    public PdShoppingCartCountRespVo addByScanCode(PdShoppingCartAddReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        // 1. 检查购物车数量限制
        Integer currentCount = baseMapper.countByUserId(userId, tenantId, orgId);
        if (currentCount >= MAX_CART_ITEMS) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR, "购物车已满，最多可添加" + MAX_CART_ITEMS + "个商品");
        }

        // 2. 解析扫码内容
        // 格式：租户ID-组织ID-SPU ID
        String scanCode = reqVo.getScanCode();
        Long pdId = parseScanCode(scanCode, tenantId, orgId);

        if (ObjectUtil.isNull(pdId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR, "无效的扫码内容");
        }
        log.info("扫码内容scanCode结果：{}", scanCode);
        log.info("扫码内容解析结果：{}", pdId);
        // 3. 查询产品信息
        PdInfoSpu spu = pdInfoSpuService.getById(pdId);
        if (ObjectUtil.isNull(spu)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "产品不存在");
        }

        // 5. 检查是否已存在
        PdShoppingCart existCart = getOne(new LambdaQueryWrapper<PdShoppingCart>()
                .eq(PdShoppingCart::getUserId, userId)
                .eq(PdShoppingCart::getPdId, pdId)
                .eq(PdShoppingCart::getTenantId, tenantId)
                .eq(PdShoppingCart::getOrgId, orgId)
                .eq(PdShoppingCart::getDeleteFlag, 0));

        if (ObjectUtil.isNotNull(existCart)) {
            // 已存在，数量加1，并更新排序号（移到最前面）
            BigDecimal newQuantity = existCart.getQuantity() != null ? existCart.getQuantity().add(BigDecimal.ONE) : BigDecimal.ONE;
            existCart.setQuantity(newQuantity);
            existCart.setSortOrder(0);
            updateById(existCart);
        } else {
            // 6. 创建购物车记录
            PdShoppingCart cart = new PdShoppingCart();
            cart.setUserId(userId);
            cart.setPdId(pdId);
            cart.setPdCode(spu.getPdCode());
            cart.setSkuCode(scanCode);
            cart.setHasRemark(0);
            cart.setSortOrder(0);
            cart.setTenantId(tenantId);
            cart.setOrgId(orgId);
            cart.setCreateBy(userId);
            cart.setUpdateBy(userId);

            save(cart);
        }

        // 7. 重新排序
        reorderCartItems(userId, tenantId, orgId);

        // 8. 返回最新数量
        Integer newCount = baseMapper.countByUserId(userId, tenantId, orgId);
        return new PdShoppingCartCountRespVo(newCount);
    }

    /**
     * 解析扫码内容
     *
     * @param scanCode 扫码内容
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @return 产品ID
     */
    private Long parseScanCode(String scanCode, Long tenantId, Long orgId) {
        if (StrUtil.isBlank(scanCode)) {
            return null;
        }

        // 直接作为产品ID解析
        try {
            return Long.parseLong(scanCode);
        } catch (NumberFormatException e) {
            log.warn("扫码内容无法解析: {}", scanCode);
        }

        return null;
    }

    /**
     * 重新排序购物车商品
     */
    private void reorderCartItems(Long userId, Long tenantId, Long orgId) {
        List<PdShoppingCart> cartList = baseMapper.selectByUserId(userId, tenantId, orgId);
        if (CollUtil.isEmpty(cartList)) {
            return;
        }

        int order = 1;
        for (PdShoppingCart cart : cartList) {
            cart.setSortOrder(order++);
            updateById(cart);
        }
    }

    /**
     * 获取购物车列表
     *
     * @return 购物车列表
     */
    public List<PdShoppingCartRespVo> getCartList() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        List<PdShoppingCart> cartList = baseMapper.selectByUserId(userId, tenantId, orgId);
        if (CollUtil.isEmpty(cartList)) {
            return CollUtil.newArrayList();
        }

        return cartList.stream().map(cart -> convertToRespVoWithLatestData(cart, tenantId, orgId)).collect(Collectors.toList());
    }

    /**
     * 分页获取购物车列表
     *
     * @param pageReqVo 分页请求参数
     * @return 分页的购物车数据
     */
    public BaseResult<Page<PdShoppingCartRespVo>> page(PdShoppingCartPageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pageReqVo.setUserId(user.getUserId());
        pageReqVo.setTenantId(user.getTenantId());
        pageReqVo.setOrgId(user.getOrgId());

        Page<PdShoppingCartRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<PdShoppingCartRespVo> result = baseMapper.page(page, pageReqVo);

        // 联查最新数据
        List<PdShoppingCartRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            records.forEach(vo -> fillLatestData(vo, user.getTenantId(), user.getOrgId()));
        }

        return BaseResult.ofSuccess(result);
    }

    /**
     * 转换实体为响应VO（联查最新数据）
     */
    private PdShoppingCartRespVo convertToRespVoWithLatestData(PdShoppingCart cart, Long tenantId, Long orgId) {
        PdShoppingCartRespVo vo = new PdShoppingCartRespVo();
        vo.setCartId(cart.getId());
        vo.setPdId(cart.getPdId());
        vo.setPdCode(cart.getPdCode());
        vo.setSkuCode(cart.getSkuCode());
        vo.setRemark(cart.getRemark());
        vo.setHasRemark(cart.getHasRemark());
        vo.setQuantity(cart.getQuantity());
        vo.setSortOrder(cart.getSortOrder());
        vo.setCreateTime(cart.getCreateTime());

        // 联查最新产品数据
        fillLatestData(vo, tenantId, orgId);

        return vo;
    }

    /**
     * 填充最新产品数据
     */
    private void fillLatestData(PdShoppingCartRespVo vo, Long tenantId, Long orgId) {
        Long pdId = vo.getPdId();
        if (ObjectUtil.isNull(pdId)) {
            return;
        }

        // 查询产品最新信息
        PdInfoSpu spu = pdInfoSpuService.getById(pdId);
        if (ObjectUtil.isNull(spu)) {
            return;
        }

        vo.setPdCnName(spu.getPdCnName());
        vo.setPdEnName(spu.getPdEnName());
        vo.setSpecsCnName(spu.getSpecsCnName());
        vo.setSpecsEnName(spu.getSpecsEnName());
        vo.setPdCnModel(spu.getPdCnModel());
        vo.setPdEnModel(spu.getPdEnModel());

        // 查询产品详细信息
        PdInfoDetail detail = pdInfoDetailService.getById(pdId);
        if (ObjectUtil.isNotNull(detail)) {
            vo.setMeterUnitName(detail.getMeterUnitName());
            vo.setPlaceOfOrigin(detail.getPlaceOrigin());
        }

        // 查询品牌名称
        vo.setBrandName(pdInfoSpuService.getBrandNameById(spu.getBrandId()));

        // 查询国家名称
        vo.setCountryName(pdInfoSpuService.getCountryNameById(detail != null ? detail.getCountryId() : null));

        // 查询价格
        vo.setPrice(pdInfoSpuService.getSamplePriceByPdId(pdId));
    }

    /**
     * 转换实体为响应VO（旧方法，保留兼容）
     */
    private PdShoppingCartRespVo convertToRespVo(PdShoppingCart cart) {
        PdShoppingCartRespVo vo = new PdShoppingCartRespVo();
        vo.setCartId(cart.getId());
        vo.setPdId(cart.getPdId());
        vo.setPdCode(cart.getPdCode());
        vo.setSkuCode(cart.getSkuCode());
        vo.setRemark(cart.getRemark());
        vo.setHasRemark(cart.getHasRemark());
        vo.setQuantity(cart.getQuantity());
        vo.setSortOrder(cart.getSortOrder());
        vo.setCreateTime(cart.getCreateTime());
        return vo;
    }

    /**
     * 获取购物车商品数量
     *
     * @return 购物车数量
     */
    public PdShoppingCartCountRespVo getCartCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Integer count = baseMapper.countByUserId(user.getUserId(), user.getTenantId(), user.getOrgId());
        return new PdShoppingCartCountRespVo(count);
    }

    /**
     * 编辑购物车商品备注
     *
     * @param reqVo 备注编辑请求
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateRemark(PdShoppingCartRemarkReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        // 1. 查询购物车记录
        PdShoppingCart cart = getById(reqVo.getCartId());
        if (ObjectUtil.isNull(cart)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "购物车商品不存在");
        }

        // 2. 验证权限
        if (!Objects.equals(cart.getUserId(), userId) ||
                !Objects.equals(cart.getTenantId(), tenantId) ||
                !Objects.equals(cart.getOrgId(), orgId)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "无权操作此购物车商品");
        }

        // 3. 更新备注
        String remark = reqVo.getRemark();
        cart.setRemark(remark);
        cart.setHasRemark(StrUtil.isNotBlank(remark) ? 1 : 0);
        cart.setUpdateBy(userId);

        return updateById(cart);
    }

    /**
     * 编辑购物车商品数量
     *
     * @param reqVo 数量编辑请求
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateQuantity(PdShoppingCartQuantityReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        // 1. 查询购物车记录
        PdShoppingCart cart = getById(reqVo.getCartId());
        if (ObjectUtil.isNull(cart)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "购物车商品不存在");
        }

        // 2. 验证权限
        if (!Objects.equals(cart.getUserId(), userId) ||
                !Objects.equals(cart.getTenantId(), tenantId) ||
                !Objects.equals(cart.getOrgId(), orgId)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "无权操作此购物车商品");
        }

        // 3. 更新数量
        BigDecimal quantity = reqVo.getQuantity();
        cart.setQuantity(ObjectUtil.isNull(quantity) ? BigDecimal.valueOf(0) : quantity);
        cart.setUpdateBy(userId);

        return updateById(cart);
    }

    /**
     * 删除购物车商品
     *
     * @param cartId 购物车ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean removeCartItem(Long cartId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        // 1. 查询购物车记录
        PdShoppingCart cart = getById(cartId);
        if (ObjectUtil.isNull(cart)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "购物车商品不存在");
        }

        // 2. 验证权限
        if (!Objects.equals(cart.getUserId(), userId) ||
                !Objects.equals(cart.getTenantId(), tenantId) ||
                !Objects.equals(cart.getOrgId(), orgId)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST, "无权操作此购物车商品");
        }

        // 3. 逻辑删除
        cart.setDeleteFlag(1);
        cart.setUpdateBy(userId);

        boolean result = updateById(cart);

        // 4. 重新排序
        if (result) {
            reorderCartItems(userId, tenantId, orgId);
        }

        return result;
    }

    /**
     * 清空购物车
     *
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean clearCart() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.clearByUserId(user.getUserId(), user.getTenantId(), user.getOrgId()) > 0;
    }

}
