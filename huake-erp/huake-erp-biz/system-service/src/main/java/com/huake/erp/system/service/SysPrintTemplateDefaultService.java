package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.entity.SysPrintTemplateDefault;
import com.huake.erp.model.system.vo.req.SysPrintTemplateUpsertVo;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.system.dao.SysPrintTemplateDefaultMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 打印模板表默认模板信息 服务实现类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Service
public class SysPrintTemplateDefaultService extends ServiceImpl<SysPrintTemplateDefaultMapper, SysPrintTemplateDefault> {

    /**
     * 新增打印模板
     * 本单据的第一个模板(含语言版本)，则设置为默认模板
     * 新增默认模板 需要将其他模板置为非默认 此模板为默认模板
     *
     * @param printTemplate 打印模板信息
     */
    public void addTemplate(SysPrintTemplateUpsertVo printTemplate) {
        //处理报关单证
        if (addDocumentTemplate(printTemplate)) {
            return;
        }
        LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                .eq(SysPrintTemplateDefault::getBillId, printTemplate.getBillId())
                .eq(SysPrintTemplateDefault::getTemplateLanguage, printTemplate.getTemplateLanguage())
                .eq(SysPrintTemplateDefault::getOrgId, printTemplate.getOrgId());
        long count = count(queryWrapper);
        // 本单据的第一个模板(含语言版本)，则设置为默认模板
        if (Objects.equals(count, NumberConstants.LONG_ZERO)) {
            addDefaultTemplate(printTemplate);
            return;
        }

        // 新增默认模板 需要将其他模板置为非默认 此模板为默认模板
        if (printTemplate.getIsDefault()) {
            // 删除其他默认模板
            removeDefaultTemplate(printTemplate);

            // 新增默认模板
            addDefaultTemplate(printTemplate);
        }
    }

    /**
     * 修改默认模板
     * 非默认模板 修改修改默认模板信息
     * 默认模板 删除之前的默认模板信息 新增当前默认 模板信息
     *
     * @param printTemplate 打印模板信息
     */
    public void updateTemplate(SysPrintTemplateUpsertVo printTemplate) {
        //处理报关单证
        if (updateDocumentTemplate(printTemplate)) {
            return;
        }
        // 移除当前模板的非默认信息
        LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                .eq(SysPrintTemplateDefault::getTemplateId, printTemplate.getTemplateId());
        remove(queryWrapper);

        // 设置默认信息
        if (BooleanUtil.isTrue(printTemplate.getIsDefault())) {
            // 删除其他默认模板
            removeDefaultTemplate(printTemplate);

            // 新增默认模板
            addDefaultTemplate(printTemplate);
        }
    }

    /**
     * 删除默认模板
     *
     * @param templateIds 模板id
     */
    public void deleteByTemplateIds(List<Long> templateIds) {
        LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                .in(SysPrintTemplateDefault::getTemplateId, templateIds);
        remove(queryWrapper);
    }

    /**
     * 获取默认模板信息
     *
     * @param printBillSetUpByRequest
     * @return 默认模板信息
     */
    public SysPrintTemplateDefault getBySysPrintBillSetUpRespVo(SysPrintBillSetUpRespVo printBillSetUpByRequest) {
        if (Objects.nonNull(printBillSetUpByRequest)) {
            LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                    .eq(SysPrintTemplateDefault::getBillId, printBillSetUpByRequest.getBillId())
                    .eq(SysPrintTemplateDefault::getTemplateLanguage, printBillSetUpByRequest.getTemplateLanguage())
                    .eq(SysPrintTemplateDefault::getOrgId, printBillSetUpByRequest.getOrgId());
            List<SysPrintTemplateDefault> list = list(queryWrapper);
            if (CollUtil.isNotEmpty(list)) {
                return list.get(NumberConstants.ZERO);
            }
        }
        return null;
    }

    /**
     * 新增默认模板设置
     *
     * @param printTemplate 打印模板信息
     */
    private void addDefaultTemplate(SysPrintTemplateUpsertVo printTemplate) {
        SysPrintTemplateDefault result = new SysPrintTemplateDefault();
        BeanUtil.copyProperties(printTemplate, result);
        save(result);
    }

    /**
     * 删除其他默认模板
     *
     * @param printTemplate 打印模板信息
     */
    private void removeDefaultTemplate(SysPrintTemplateUpsertVo printTemplate) {
        // 删除本语言的其他默认模板
        LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                .eq(SysPrintTemplateDefault::getBillId, printTemplate.getBillId())
                .eq(SysPrintTemplateDefault::getTemplateLanguage, printTemplate.getTemplateLanguage())
                .eq(SysPrintTemplateDefault::getOrgId, printTemplate.getOrgId());
        remove(queryWrapper);
    }

    // 模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同
    List<Integer> templateTypeList = List.of(NumberConstants.ONE, NumberConstants.TWO, NumberConstants.
            THREE, NumberConstants.FOUR, NumberConstants.FIVE, NumberConstants.SIX);

    // 判断 模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同
    public Boolean addDocumentTemplate(SysPrintTemplateUpsertVo printTemplate) {
        if (null != printTemplate.getTemplateDocumentType() &&
                templateTypeList.stream().anyMatch(id -> id.equals(printTemplate.getTemplateDocumentType()))) {
            List<SysPrintTemplateDefault> list = this.getSysPrintTemplateDefault(printTemplate);
            // 新增默认模板 需要将其他模板置为非默认 此模板为默认模板
            if (printTemplate.getIsDefault()) {
                // 删除其他默认模板
                removeDefaultTemplateInfo(list);
            }
            // 本单据的第一个模板(含语言版本)，则设置为默认模板
            if (CollectionUtil.isEmpty(list) || printTemplate.getIsDefault()) {
                // 新增默认模板
                addDefaultTemplate(printTemplate);
            }
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    // 判断 模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同
    public Boolean updateDocumentTemplate(SysPrintTemplateUpsertVo printTemplate) {

        if (null != printTemplate.getTemplateDocumentType() &&
                templateTypeList.stream().anyMatch(id -> id.equals(printTemplate.getTemplateDocumentType()))) {
            // 移除当前模板的非默认信息
            LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                    .eq(SysPrintTemplateDefault::getTemplateId, printTemplate.getTemplateId());
            remove(queryWrapper);

            // 设置默认信息
            if (printTemplate.getIsDefault()) {
                // 删除其他默认模板
                removeDefaultTemplateInfo(this.getSysPrintTemplateDefault(printTemplate));

                // 新增默认模板
                addDefaultTemplate(printTemplate);
            }

            return Boolean.TRUE;
        }
        return Boolean.FALSE;

    }

    /**
     * 报关单证 删除其他默认模板
     *
     * @param list 打印模板信息
     */
    private void removeDefaultTemplateInfo(List<SysPrintTemplateDefault> list) {
        if (CollectionUtil.isNotEmpty(list)) {
            LambdaQueryWrapper<SysPrintTemplateDefault> queryWrapper = new LambdaQueryWrapper<SysPrintTemplateDefault>()
                    .in(SysPrintTemplateDefault::getTemplateDefaultId, list.stream().map(obj -> obj.getTemplateDefaultId()).collect(Collectors.toList()));
            remove(queryWrapper);
        }
    }

    /**
     * 报关单证 获取默认模板
     *
     * @param param
     */
    private List<SysPrintTemplateDefault> getSysPrintTemplateDefault(SysPrintTemplateUpsertVo param) {
        SysPrintTemplateDefault sysPrintTemplateDefault = new SysPrintTemplateDefault();
        sysPrintTemplateDefault.setOrgId(param.getOrgId());
        sysPrintTemplateDefault.setTemplateLanguage(param.getTemplateLanguage());
        return baseMapper.templateList(sysPrintTemplateDefault, List.of(param.getBillId()),
                List.of(param.getTemplateDocumentType()));
    }
}
