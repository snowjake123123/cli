package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysProductName;
import com.huake.erp.model.system.vo.req.SysProductNameReqVo;
import com.huake.erp.model.system.vo.req.SysProductNameVo;
import com.huake.erp.model.system.vo.resp.SysProductNamePageVo;
import com.huake.erp.system.dao.SysProductNameMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 产品名称业务层
 *
 * @author kimi
 * @since 2022-12-22
 **/
@Service
@Slf4j
public class SysProductNameService extends ServiceImpl<SysProductNameMapper, SysProductName> {
    @Resource
    private SysProductAttributeService sysProductAttributeService;

    /**
     * 新增产品名称
     *
     * @param productNameVo 产品名称
     * @return 是否成功
     */
    public BaseResult<Integer> insert(SysProductNameVo productNameVo) {
        if (!checkAttributeTypeName(productNameVo)) {
            return BaseResult.ofFail(AdminErrorCode.PRODUCT_NAME_EXIST);
        }
        SysProductName productName = new SysProductName();
        BeanUtil.copyProperties(productNameVo, productName);
        productName.setOrgId(SecurityUtil.getUser().getOrgId());
        productName.setProductNameId(IdWorker.getId());
        productName.setStatus(EnableDisableEnum.ENABLE.getValue());
        return BaseResult.ofSuccess(baseMapper.insert(productName));
    }

    /**
     * 修改产品名称
     *
     * @param productNameVo 产品名称
     * @return 是否成功
     */
    public BaseResult<Integer> update(SysProductNameVo productNameVo) {
        if (!checkAttributeTypeName(productNameVo)) {
            return BaseResult.ofFail(AdminErrorCode.PRODUCT_NAME_EXIST);
        }
        SysProductName productName = baseMapper.selectById(productNameVo.getProductNameId());
        if (Objects.isNull(productName)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        BeanUtil.copyProperties(productNameVo, productName);
        return BaseResult.ofSuccess(baseMapper.updateById(productName));
    }

    /**
     * 查询产品名称列表
     *
     * @return 查询结果
     */
    public BaseResult<List<SysProductNamePageVo>> getProductNameList(SysProductNameReqVo productNameReqVo) {
        productNameReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<SysProductNamePageVo> attributeTypeList =
                baseMapper.getProductNameList(productNameReqVo);
        return BaseResult.ofSuccess(attributeTypeList);
    }


    /**
     * 分页查询产品名称列表
     *
     * @return 查询结果
     */
    public BaseResult<Page<SysProductNamePageVo>> getProductNamePage(SysProductNameReqVo productNameReqVo) {
        List<SysProductNamePageVo> attributeTypeList = getProductNameList(productNameReqVo).getData();
        //PageUtil的静态方法getPage（待分页集合，页码，页面大小），组装page，分页
        return BaseResult.ofSuccess(PageUtil
                .getPage(attributeTypeList, productNameReqVo.getPageNum(), productNameReqVo.getPageSize()));
    }

    /**
     * 验证唯一
     *
     * @param productNameVo 产品名称
     * @return 查询结果
     */
    private boolean checkAttributeTypeName(SysProductNameVo productNameVo) {
        LambdaQueryWrapper<SysProductName> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysProductName::getProductName, productNameVo.getProductName())
                .eq(SysProductName::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysProductName::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(!Objects.isNull(productNameVo.getProductNameId()),
                        SysProductName::getProductNameId,
                        productNameVo.getProductNameId());
        Long count = baseMapper.selectCount(lqw);
        return count <= 0;
    }


    /**
     * 查询单条产品名称
     *
     * @param productNameId 产品名称主键
     * @return 查询结果
     */
    public BaseResult<SysProductNamePageVo> getProductNameById(Long productNameId) {
        return BaseResult.ofSuccess(baseMapper.getProductNameById(productNameId));
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        log.info("delete idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        sysProductAttributeService.deleteByproductNameId(idList);
        LambdaUpdateWrapper<SysProductName> lqw = new LambdaUpdateWrapper<>();
        lqw.set(SysProductName::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), SysProductName::getProductNameId, idList);
        return BaseResult.ofSuccess(baseMapper.update(lqw));
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 启用禁用对象
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "status");
    }
}
