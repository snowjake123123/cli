package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.enums.ReviewCycleEnum;
import com.huake.erp.model.system.vo.req.SysBrandReqVo;
import com.huake.erp.model.system.vo.req.SysBrandVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysBrandDetailVo;
import com.huake.erp.model.system.vo.resp.SysBrandPageVo;
import com.huake.erp.system.api.dto.BrandSignInfoDto;
import com.huake.erp.system.dao.SysBrandMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 品牌信息表(SysBrand)表服务实现类
 *
 * @author kimi
 * @since 2022-11-16
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.BRAND_LOGO})
public class SysBrandService extends ServiceImpl<SysBrandMapper, SysBrand> implements IFileObjService {
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 通过ID查询单条数据
     *
     * @param brandId 主键
     * @return 实例对象
     */
    public BaseResult<SysBrandDetailVo> getBrandById(Long brandId) {
        // 组织参与查询条件，其它组织的品牌查不到即按无数据处理
        SysBrandDetailVo detailVo = baseMapper.getBrandById(brandId, SecurityUtil.getUser().getOrgId());
        if (detailVo == null) {
            return BaseResult.ofFail(AdminErrorCode.BRAND_NOT_EXIST);
        }
        detailVo.setReviewCycleValue(ReviewCycleEnum.getByDescription(detailVo.getReviewCycle()));
        //查询文件详情信息
        detailVo.setFileResp(fileRelatedSearchService.getFullFileByObjId(brandId));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 分页查询
     *
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysBrandPageVo>> pageBrand(SysBrandReqVo brandReqVo) {
        brandReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysBrandPageVo> page = new Page<>(brandReqVo.getPageNum(), brandReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectBrandList(page, brandReqVo));
    }

    /**
     * 品牌列表
     *
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysBrandPageVo>> getBrandList(SysBrandReqVo brandReqVo) {
        brandReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.selectBrandList(brandReqVo));
    }

    /**
     * 新增数据
     *
     * @param brandVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(SysBrandVo brandVo) {
        log.info("Insert brand information，data:{}", brandVo);
        if (Boolean.FALSE.equals(ReviewCycleEnum.checkValue(brandVo.getReviewCycleValue()))) {
            return BaseResult.ofFail(AdminErrorCode.REVIEW_CYCLE_INVALID);
        }
        // 校验是否存在同名品牌
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (checkBrandNameUnique(brandVo.getBrandNameCn(), null, orgId)) {
            return BaseResult.ofFail(AdminErrorCode.BRAND_EXIST);
        }
        SysBrand brand = new SysBrand();
        BeanUtil.copyProperties(brandVo, brand);
        brand.setReviewCycle(ReviewCycleEnum.getByValue(brandVo.getReviewCycleValue()));
        brand.setBrandId(IdWorker.getId());
        brand.setOrgId(orgId);
        // 文件上传
        sysFileService.updateFileRelated(brandVo.getFileReq(), brand.getBrandId());
        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(brand.getBrandId());
        if (CollUtil.isNotEmpty(file)) {
            brand.setLogoId(file.get(0).getRelatedId());
        }
        return BaseResult.ofSuccess(baseMapper.insert(brand));
    }


    /**
     * 校验品牌名称是否存在
     *
     * @param brandName 品牌名称
     * @param brandId   品牌id
     * @return 是否唯一
     */
    private boolean checkBrandNameUnique(String brandName, Long brandId, Long orgId) {
        // 校验是否存在同名品牌
        LambdaQueryWrapper<SysBrand> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysBrand::getBrandNameCn, brandName)
                .eq(SysBrand::getOrgId, orgId)
                .ne(!Objects.isNull(brandId), SysBrand::getBrandId, brandId);
        long count = baseMapper.selectCount(lqw);
        return count > 0;
    }

    /**
     * 修改数据
     *
     * @param brandVo 实例对象
     * @return 是否成功
     */
    public BaseResult<Integer> update(SysBrandVo brandVo) {
        log.info("Update brand information，data:{}", brandVo);
        if (Boolean.FALSE.equals(ReviewCycleEnum.checkValue(brandVo.getReviewCycleValue()))) {
            return BaseResult.ofFail(AdminErrorCode.REVIEW_CYCLE_INVALID);
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (checkBrandNameUnique(brandVo.getBrandNameCn(), orgId, brandVo.getBrandId())) {
            return BaseResult.ofFailWithArgs(AdminErrorCode.BRAND_EXIST);
        }
        SysBrand brand = super.getById(brandVo.getBrandId());
        if (Objects.isNull(brand) || brand.getDeleteFlag().equals(NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.BRAND_NOT_EXIST);
        }
        //附件处理
        sysFileService.updateFileRelated(brandVo.getFileReq(), brandVo.getBrandId());
        BeanUtil.copyProperties(brandVo, brand);
        brand.setReviewCycle(ReviewCycleEnum.getByValue(brandVo.getReviewCycleValue()));
        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(brand.getBrandId());
        if (CollUtil.isNotEmpty(file)) {
            brand.setLogoId(file.get(0).getRelatedId());
        } else {
            brand.setLogoId(null);
        }
        return BaseResult.ofSuccess(baseMapper.updateById(brand));
    }

    /**
     * 逻辑删除数据
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> deleteBrand(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        baseMapper.delete(idList);
        sysFileService.deleteFileByObjIds(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 启用禁用
     *
     * @param reqVo 启用禁用视图
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper());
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
        List<SysBrand> manages = this.list(new LambdaQueryWrapper<SysBrand>()
                .in(SysBrand::getBrandId, ids));
        for (SysBrand info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBrandNameCn());
            model.setObjId(info.getBrandId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取品牌签名信息
     *
     * @param brandId 品牌ID
     * @return 品牌签名信息
     */
    public BaseResult<BrandSignInfoDto> getBrandSignInfo(Long brandId) {
        try {
            SysBrand brand = this.getById(brandId);
            // 品牌属于其它组织时按无数据处理，避免用其它组织的id查看品牌
            if (brand == null || !Objects.equals(brand.getOrgId(), SecurityUtil.getUser().getOrgId())) {
                return BaseResult.ofSuccess(null);
            }

            BrandSignInfoDto dto = BrandSignInfoDto.builder()
                    .brandSite(StrUtil.nullToDefault(brand.getBrandSite(), ""))
                    .brandNameCn(StrUtil.nullToDefault(brand.getBrandNameCn(), ""))
                    .brandNameEn(StrUtil.nullToDefault(brand.getBrandNameEn(), ""))
                    .brandLogoId(StrUtil.nullToDefault(String.valueOf(brand.getLogoId()), ""))
                    .telephone(StrUtil.nullToDefault(brand.getTelephone(), ""))
                    .businessAddress(StrUtil.nullToDefault(brand.getBusinessAddress(), ""))
                    .businessAddressEn(StrUtil.nullToDefault(brand.getBusinessAddressEn(), ""))
                    .brandPostCode(StrUtil.nullToDefault(brand.getPostCode(), ""))
                    .build();

            return BaseResult.ofSuccess(dto);
        } catch (Exception e) {
            log.error("获取品牌签名信息失败, brandId: {}", brandId, e);
            return BaseResult.ofFail(AdminErrorCode.E12503);
        }
    }
}
