package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.vo.req.MainIndustryEditCategoryDataVo;
import com.huake.erp.product.vo.req.MainIndustryEditDataVo;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 主营行业修改
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-05
 */
@Service
public class PdMainIndustryEditDataBuildService {

    @Resource
    private ProductMainIndustryService mainIndustryService;
    @Resource
    private ProductIndustryCategoryService categoryService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 组装数据 反射调用，勿删
     */
    @ReflectionMethod
    public MainIndustryEditDataVo getMainIndustryEditData(Long id) {
        List<MainIndustryEditDataVo> editData = getMainIndustryEditData(CollUtil.toList(id));
        return CollUtil.isEmpty(editData) ? null : editData.get(0);
    }

    /**
     * 反射调用，勿删
     */
    public List<MainIndustryEditDataVo> getMainIndustryEditData(List<Long> idList) {
        List<MainIndustryEditDataVo> mainIndustryEditDataVos = new ArrayList<>();
        if (CollUtil.isEmpty(idList)) {
            return CollUtil.newArrayList();
        }
        List<ProductMainIndustry> mainIndustries = mainIndustryService.listByIds(idList);
        if (CollUtil.isEmpty(mainIndustries)) {
            return CollUtil.newArrayList();
        }
        Map<Long, ProductMainIndustry> mainIndustryMap =
                mainIndustries.stream().collect(Collectors.toMap(ProductMainIndustry::getIndustryId, p -> p));

        // 查询文件名称
        Map<Long, List<BizFileResp>> fileMap =
                fileRelatedSearchService.getFullFileMapByObjId(idList, FileObjTypeEnum.MAIN_INDUSTRY.getObjType());

        List<MainIndustryEditCategoryDataVo> mainIndustryCategories = categoryService.getCategoryByIndustryIds(idList);
        Map<Long, MainIndustryEditCategoryDataVo> categoryMap =
                mainIndustryCategories.stream().collect(
                        Collectors.toMap(MainIndustryEditCategoryDataVo::getIndustryId, Function.identity())
                );
        idList.forEach(id -> {
            ProductMainIndustry mainIndustry = mainIndustryMap.get(id);
            MainIndustryEditDataVo mainIndustryEditDataVo = new MainIndustryEditDataVo();
            BeanUtils.copyProperties(mainIndustry, mainIndustryEditDataVo);
            mainIndustryEditDataVo.setCategoryName(categoryMap.get(id).getCategoryName());
            List<BizFileResp> bizFileResps = fileMap.get(id);
            if (CollUtil.isNotEmpty(bizFileResps)) {
                bizFileResps.forEach(i -> {
                    if (Objects.nonNull(mainIndustry.getCnRelatedId()) && mainIndustry.getCnRelatedId().equals(i.getRelatedId())) {
                        mainIndustryEditDataVo.setFileName(i.getFileRealName());
                    }
                    if (Objects.nonNull(mainIndustry.getEnRelatedId())
                            && mainIndustry.getEnRelatedId().equals(i.getRelatedId())) {
                        mainIndustryEditDataVo.setEnFileName(i.getFileRealName());
                    }
                });
            }
            mainIndustryEditDataVos.add(mainIndustryEditDataVo);
        });

        return mainIndustryEditDataVos;
    }

}
