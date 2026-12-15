package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysProductAttribute;
import com.huake.erp.model.system.entity.SysProductAttributeParam;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysProductAttributeReqVo;
import com.huake.erp.model.system.vo.req.SysProductAttributeVo;
import com.huake.erp.model.system.vo.resp.SysProductAttributePageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysProductAttributeMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 产品属性业务层
 *
 * @author kimi
 * @since 2022-12-22
 **/
@Service
@Slf4j
public class SysProductAttributeService extends ServiceImpl<SysProductAttributeMapper, SysProductAttribute> {

    /**
     * 编码规则服务对象
     */
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
//    @Resource
//    private SysProductAttributeUnitService sysProductAttributeUnitService;
    @Resource
    private SysProductAttributeParamService sysProductAttributeParamService;

    /**
     * 新增
     *
     * @param productAttributeVo 数据对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(SysProductAttributeVo productAttributeVo) {
        log.info("add product attributes，vo：{}", productAttributeVo);
        //校验唯一性
        if (!checkAttributeName(productAttributeVo)) {
            return BaseResult.ofFail(AdminErrorCode.PRODUCT_ATTRIBUTE_EXIST);
        }
        SysProductAttribute productAttribute = new SysProductAttribute();
        BeanUtil.copyProperties(productAttributeVo, productAttribute);
        productAttribute.setAttributeId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ATTRIBUTE, BizSourceBillTypeEnum.PRODUCT_ATTRIBUTE,
                productAttribute.getAttributeId(), productAttribute.getAttributeCode(), productAttribute.getOrgId(), productAttribute.getTenantId());
        productAttribute.setAttributeCode(sysCodeRuleBillService.getCodeAndValidRepeatSimple(paramVo));

        productAttribute.setAttributeStatus(EnableDisableEnum.ENABLE.getValue());

        SecurityUserInfo user = SecurityUtil.getUser();
        productAttribute.setOrgId(user.getOrgId());
        productAttribute.setTenantId(user.getTenantId());
        baseMapper.insert(productAttribute);

        // 新增产品属性单位
//        sysProductAttributeUnitService.upsert(productAttribute.getAttributeId(), productAttributeVo.getAttributeUnitNameList());

        // 新增产品规格参数枚举
        sysProductAttributeParamService.upsert(productAttribute.getAttributeId(), productAttributeVo.getAttributeParamList());

        return BaseResult.ofSuccess();
    }

    /**
     * 校验唯一性
     *
     * @param productAttributeVo 校验对象
     * @return 是否唯一：反转后结果
     */
    private boolean checkAttributeName(SysProductAttributeVo productAttributeVo) {
        log.info("check product attributes，vo：{}", productAttributeVo);
        LambdaQueryWrapper<SysProductAttribute> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysProductAttribute::getProductNameId, productAttributeVo.getProductNameId())
                .eq(SysProductAttribute::getAttributeName, productAttributeVo.getAttributeName())
                .eq(SysProductAttribute::getProductModel, productAttributeVo.getProductModel())
                .eq(SysProductAttribute::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(!Objects.isNull(productAttributeVo.getAttributeId()),
                        SysProductAttribute::getAttributeId, productAttributeVo.getAttributeId());
        Long count = baseMapper.selectCount(lqw);
        return count <= 0;
    }

    /**
     * 更新数据
     *
     * @param productAttributeVo 数据对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(SysProductAttributeVo productAttributeVo) {
        log.info("update product attributes，vo：{}", productAttributeVo);
        if (!checkAttributeName(productAttributeVo)) {
            return BaseResult.ofFail(AdminErrorCode.PRODUCT_ATTRIBUTE_EXIST);
        }
        SysProductAttribute productAttribute = getById(productAttributeVo.getAttributeId());
        if (Objects.isNull(productAttribute)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        BeanUtil.copyProperties(productAttributeVo, productAttribute);

        // 修改产品属性单位
//        sysProductAttributeUnitService.upsert(productAttribute.getAttributeId(), productAttributeVo.getAttributeUnitNameList());
        // 修改产品规格参数枚举
        sysProductAttributeParamService.upsert(productAttribute.getAttributeId(), productAttributeVo.getAttributeParamList());
        return BaseResult.ofSuccess(baseMapper.updateById(productAttribute));
    }

    /**
     * 列表
     *
     * @param productAttributeReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysProductAttributePageVo>> getAttributeList(
            SysProductAttributeReqVo productAttributeReqVo) {
        log.info("query product attributes list，vo：{}", productAttributeReqVo);
        return BaseResult.ofSuccess(baseMapper.getProductAttributeList(productAttributeReqVo));
    }

    /**
     * 分页
     *
     * @param productAttributeReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysProductAttributePageVo>> getAttributePage(
            SysProductAttributeReqVo productAttributeReqVo) {
        log.info("query product attributes page，vo：{}", productAttributeReqVo);
        Page<SysProductAttributePageVo> page =
                new Page<>(productAttributeReqVo.getPageNum(), productAttributeReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getProductAttributeList(productAttributeReqVo, page));
    }

    /**
     * 单条查询
     *
     * @param attributeById 主键
     * @return 查询结果
     */
    public BaseResult<SysProductAttributePageVo> getAttributeById(Long attributeById) {
        log.info("query product attributes by id，id：{}", attributeById);
        SysProductAttributePageVo productAttribute = baseMapper.getProductAttributeById(attributeById);
        // 获取对应产品属性规格参数枚举
        List<SysProductAttributeParam> productAttributeParams = sysProductAttributeParamService.list(new LambdaQueryWrapper<SysProductAttributeParam>()
                .eq(SysProductAttributeParam::getAttributeId, attributeById));
        productAttribute.setAttributeParamList(productAttributeParams);
        return BaseResult.ofSuccess(productAttribute);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        log.info("delete product attributes，ids：{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<SysProductAttribute> lqw = new LambdaUpdateWrapper<>();
        lqw.set(SysProductAttribute::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), SysProductAttribute::getAttributeId, idList);
        return BaseResult.ofSuccess(baseMapper.update(lqw));
    }

    /**
     * 根据产品名称批量删除
     *
     * @param productNameIdList 产品名称id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteByproductNameId(List<Long> productNameIdList) {
        log.info("delete product attributes by ids：{}", productNameIdList);
        if (CollUtil.isEmpty(productNameIdList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<SysProductAttribute> lqw = new LambdaUpdateWrapper<>();
        lqw.set(SysProductAttribute::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(productNameIdList), SysProductAttribute::getProductNameId, productNameIdList);
        return BaseResult.ofSuccess(baseMapper.update(lqw));
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 启用禁用对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        log.info("enable or disable product attributes，reqVo：{}", reqVo);
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "attribute_status");
    }
}
